package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.data.model.ReportItem
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.ReportInsert
import com.mohamedshehata.store.core.data.remote.ReportStatusUpdate
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult

/**
 * الإبلاغ عن الصفحات: الزائر يرسل، والأدمن يراجع ويقرر.
 * الإبلاغ لا يحذف شيئًا تلقائيًا؛ القرار للأدمن.
 */
class ReportRepository(
    private val api: ApiClient,
    private val auth: AuthRepository,
    private val sessionManager: SessionManager
) {

    suspend fun submit(developerId: String, reason: String, details: String): AppResult<Unit> {
        if (reason.isBlank()) return AppResult.Failure(StoreError.Validation(com.mohamedshehata.store.core.R.string.error_report_reason_required))
        val session = auth.ensureSession()
        if (session is AppResult.Failure) return session
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return safeApiCall {
            api.reportsApi.create(ReportInsert(developerId, userId, reason.trim(), details.trim()))
            Unit
        }
    }

    /** قائمة الإبلاغات (للأدمن فقط، وRLS تفرض ذلك). */
    suspend fun list(status: String? = null): AppResult<List<ReportItem>> = safeApiCall {
        api.reportsApi.list(statusFilter = status?.let { "eq.$it" })
    }

    suspend fun setStatus(reportId: String, status: String): AppResult<Unit> = safeApiCall {
        api.reportsApi.updateStatus("eq.$reportId", ReportStatusUpdate(status))
        Unit
    }
}
