package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.data.model.PasswordLoginRequest
import com.mohamedshehata.store.core.data.model.RefreshTokenRequest
import com.mohamedshehata.store.core.data.model.SignUpRequest
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.session.Session
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * المصادقة: دخول المطوّر، تسجيل جديد، تجديد الجلسة، وجلسة الزائر المجهولة.
 * كلمات المرور لا تُحفظ في التطبيق؛ Supabase Auth هو المسؤول عنها.
 */
class AuthRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager
) {

    val currentSession: Session? get() = sessionManager.cached()

    /** جلسة الزائر: تُنشأ مرة واحدة عند أول إجراء يحتاج مستخدمًا (تقييم، متابعة). */
    suspend fun ensureSession(): AppResult<Session> {
        // رابط يفتح التطبيق قد يسبق استعادة الجلسة
        if (sessionManager.cached() == null) sessionManager.restore()
        val existing = sessionManager.cached()
        if (existing != null && !existing.isExpiring()) return AppResult.Success(existing)
        if (existing != null) {
            val refreshed = refresh()
            if (refreshed is AppResult.Success || sessionManager.cached() != null) return refreshed
        }
        return signInAnonymously()
    }

    suspend fun signInAnonymously(): AppResult<Session> {
        val result = safeApiCall { api.authApi.signInAnonymously(kotlinx.serialization.json.JsonObject(emptyMap())) }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val body = result.data
                if (body.accessToken == null) {
                    AppResult.Failure(StoreError.Validation(R.string.error_anonymous_disabled))
                } else {
                    sessionManager.save(body, role = Session.ROLE_VISITOR, isAnonymous = true)
                    AppResult.Success(sessionManager.cached()!!)
                }
            }
        }
    }

    suspend fun login(email: String, password: String): AppResult<Session> {
        val result = safeApiCall { api.authApi.login(PasswordLoginRequest(email.trim(), password)) }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val body = result.data
                if (body.accessToken == null) {
                    AppResult.Failure(StoreError.Validation(R.string.error_wrong_credentials))
                } else {
                    sessionManager.save(body, role = Session.ROLE_DEVELOPER, isAnonymous = false)
                    AppResult.Success(sessionManager.cached()!!)
                }
            }
        }
    }

    /** ينشئ حساب Auth فقط. إنشاء الملف الشخصي مسؤولية ProfileRepository. */
    suspend fun signUp(email: String, password: String): AppResult<Session> {
        val result = safeApiCall { api.authApi.signUp(SignUpRequest(email.trim(), password)) }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val body = result.data
                if (body.accessToken == null) {
                    AppResult.Failure(StoreError.Validation(R.string.error_email_confirmation_required))
                } else {
                    sessionManager.save(body, role = Session.ROLE_DEVELOPER, isAnonymous = false)
                    AppResult.Success(sessionManager.cached()!!)
                }
            }
        }
    }

    /** يجدد التوكن إن كان قارب الانتهاء. */
    suspend fun refresh(): AppResult<Session> {
        val session = withContext(Dispatchers.IO) { api.refresher.fresh() }
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return if (session.isExpiring()) AppResult.Failure(StoreError.Network())
        else AppResult.Success(session)
    }

    /** يضمن توكنًا صالحًا قبل أي كتابة. */
    suspend fun requireValidToken(): AppResult<String> {
        val session = sessionManager.cached()
            ?: return AppResult.Failure(StoreError.Unauthorized())
        if (!session.isExpiring()) return AppResult.Success(session.accessToken)
        return when (val refreshed = refresh()) {
            is AppResult.Failure -> refreshed
            is AppResult.Success -> AppResult.Success(refreshed.data.accessToken)
        }
    }

    /** تغيير كلمة المرور للحساب الحالي. */
    suspend fun changePassword(newPassword: String): AppResult<Unit> {
        val token = requireValidToken()
        if (token is AppResult.Failure) return token
        return safeApiCall {
            api.authApi.updatePassword(com.mohamedshehata.store.core.data.remote.PasswordUpdate(newPassword))
            Unit
        }
    }

    /** خروج المطوّر: يمسح الجلسة، ويعود التطبيق لوضع الزائر عند أول إجراء. */
    suspend fun logout() {
        sessionManager.clear()
    }
}
