package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.model.AuthResponse
import com.mohamedshehata.store.core.data.model.RefreshTokenRequest
import com.mohamedshehata.store.core.data.session.Session
import com.mohamedshehata.store.core.data.session.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** يجدد التوكن المنتهي، طلب واحد في كل مرة. */
class SessionRefresher(private val sessions: SessionManager) {

    private val client = OkHttpClient()

    @Synchronized
    fun fresh(): Session? {
        val current = sessions.cached() ?: return null
        if (!current.isExpiring()) return current
        try {
            val json = SupabaseJson.encodeToString(
                RefreshTokenRequest.serializer(), RefreshTokenRequest(current.refreshToken)
            )
            val request = Request.Builder()
                .url("${AppConfig.supabaseUrl}/auth/v1/token?grant_type=refresh_token")
                .header("apikey", AppConfig.supabaseAnonKey)
                .post(json.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = SupabaseJson.decodeFromString(AuthResponse.serializer(), response.body!!.string())
                    runBlocking { sessions.save(body, current.role, current.isAnonymous) }
                } else if (response.code in listOf(400, 401, 403)) {
                    runBlocking { sessions.clear() }
                }
            }
        } catch (_: Exception) {
            // انقطاع الشبكة لا يسجّل خروج المستخدم
        }
        return sessions.cached()
    }
}
