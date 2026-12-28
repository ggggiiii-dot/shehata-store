package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.model.Invitation
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.InvitationInsert
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult

/** دعوات المطوّر إلى صفحته، بروابط تُفتح داخل المتجر. */
class InvitationRepository(
    private val api: ApiClient,
    private val auth: AuthRepository,
    private val sessionManager: SessionManager
) {

    suspend fun list(): AppResult<List<Invitation>> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return safeApiCall { api.invitationsApi.list("eq.$developerId") }
    }

    suspend fun create(maxUses: Int = 1, expiresInDays: Int = 30): AppResult<Invitation> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        val result = safeApiCall {
            api.invitationsApi.create(InvitationInsert(developerId, maxUses, expiresInDays))
        }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> result.data.firstOrNull()
                ?.let { AppResult.Success(it) }
                ?: AppResult.Failure(StoreError.Unknown())
        }
    }

    /** رابط الدعوة: يفتح صفحة المطوّر في المتجر مباشرة. */
    /** يحسب استخدام الدعوة ويتابع الصفحة. النتيجة: ok / already / own / invalid */
    suspend fun redeem(code: String): AppResult<String> {
        val session = auth.ensureSession()
        if (session is AppResult.Failure) return session
        return safeApiCall {
            api.invitationsApi.redeem(com.mohamedshehata.store.core.data.remote.RedeemRequest(code))
        }
    }

    fun inviteLink(username: String, code: String): String =
        "${AppConfig.pageDeepLink(username)}?invite=$code"
}
