package com.mohamedshehata.store.core.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mohamedshehata.store.core.data.model.AuthResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** مخزن الجلسة على الجهاز (DataStore). يبقى بعد إغلاق التطبيق. */
private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

/**
 * يحفظ الجلسة الحالية ويعرضها لحظيًا، ويحفظ آخر وقت قرأنا فيه الإشعارات.
 * الجلسة متاحة في الذاكرة (cached) لأن اعتراض الشبكة يحتاجها بشكل متزامن.
 */
class SessionManager(private val context: Context) {

    private object Keys {
        val userId = stringPreferencesKey("user_id")
        val accessToken = stringPreferencesKey("access_token")
        val refreshToken = stringPreferencesKey("refresh_token")
        val expiresAt = longPreferencesKey("expires_at")
        val role = stringPreferencesKey("role")
        val isAnonymous = stringPreferencesKey("is_anonymous")
        val lastNotificationSeenAt = longPreferencesKey("last_notification_seen_at")
        val displayName = stringPreferencesKey("display_name")
    }

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    /** يُقرأ من اعتراض الشبكة بشكل متزامن. */
    fun cached(): Session? = _session.value

    val displayName: Flow<String> = context.sessionDataStore.data.map { it[Keys.displayName] ?: "" }

    val lastNotificationSeenAt: Flow<Long> =
        context.sessionDataStore.data.map { it[Keys.lastNotificationSeenAt] ?: 0L }

    /** يُستدعى مرة عند بدء التطبيق. */
    suspend fun restore() {
        val prefs = context.sessionDataStore.data.first()
        val userId = prefs[Keys.userId]
        val access = prefs[Keys.accessToken]
        val refresh = prefs[Keys.refreshToken]
        _session.value = if (!userId.isNullOrBlank() && !access.isNullOrBlank() && !refresh.isNullOrBlank()) {
            Session(
                userId = userId,
                accessToken = access,
                refreshToken = refresh,
                expiresAtMillis = prefs[Keys.expiresAt] ?: 0L,
                role = prefs[Keys.role] ?: Session.ROLE_VISITOR,
                isAnonymous = prefs[Keys.isAnonymous] != "false"
            )
        } else {
            null
        }
    }

    suspend fun save(auth: AuthResponse, role: String, isAnonymous: Boolean, displayName: String = "") {
        val userId = auth.user?.id ?: return
        val access = auth.accessToken ?: return
        val refresh = auth.refreshToken ?: return
        val expires = Jwt.expiryMillis(access).takeIf { it > 0L }
            ?: (System.currentTimeMillis() + (auth.expiresIn ?: 3600L) * 1000L)

        val session = Session(
            userId = userId,
            accessToken = access,
            refreshToken = refresh,
            expiresAtMillis = expires,
            role = role,
            isAnonymous = isAnonymous
        )
        _session.value = session
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.userId] = session.userId
            prefs[Keys.accessToken] = session.accessToken
            prefs[Keys.refreshToken] = session.refreshToken
            prefs[Keys.expiresAt] = session.expiresAtMillis
            prefs[Keys.role] = session.role
            prefs[Keys.isAnonymous] = session.isAnonymous.toString()
            if (displayName.isNotBlank()) prefs[Keys.displayName] = displayName
        }
    }

    /** يحدّث الدور بعد قراءة الملف الشخصي (زائر صار مطوّرًا بعد التسجيل). */
    suspend fun updateRole(role: String) {
        val current = _session.value ?: return
        val updated = current.copy(role = role, isAnonymous = role == Session.ROLE_VISITOR)
        _session.value = updated
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.role] = role
            prefs[Keys.isAnonymous] = updated.isAnonymous.toString()
        }
    }

    suspend fun setDisplayName(name: String) {
        context.sessionDataStore.edit { prefs -> prefs[Keys.displayName] = name }
    }

    suspend fun setLastNotificationSeenAt(epochMillis: Long) {
        context.sessionDataStore.edit { prefs -> prefs[Keys.lastNotificationSeenAt] = epochMillis }
    }

    /** قراءة مرة واحدة لآخر وقت قرأنا فيه الإشعارات. */
    suspend fun lastNotificationSeenOnce(): Long =
        context.sessionDataStore.data.first()[Keys.lastNotificationSeenAt] ?: 0L

    suspend fun clear() {
        _session.value = null
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.userId)
            prefs.remove(Keys.accessToken)
            prefs.remove(Keys.refreshToken)
            prefs.remove(Keys.expiresAt)
            prefs.remove(Keys.role)
            prefs.remove(Keys.isAnonymous)
            prefs.remove(Keys.displayName)
        }
    }
}
