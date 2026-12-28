package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.model.Review
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.ReviewInsert
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult

/**
 * التقييمات: من 1 إلى 10، مع ملاحظات اختيارية.
 * التقييم مرتبط بالجهاز/الجلسة المجهولة، ولا يحتاج حسابًا.
 */
class ReviewRepository(
    private val api: ApiClient,
    private val auth: AuthRepository,
    private val sessionManager: SessionManager
) {

    suspend fun listForApp(appId: String, limit: Int = 50, offset: Int = 0): AppResult<List<Review>> =
        safeApiCall { api.reviewsApi.listForApp("eq.$appId", limit = limit, offset = offset) }

    /** تقييمي أنا لهذا التطبيق، إن وُجد. */
    suspend fun myReview(appId: String): AppResult<Review?> {
        val userId = sessionManager.cached()?.userId ?: return AppResult.Success(null)
        return safeApiCall {
            api.reviewsApi.myReviewForApp("eq.$appId", "eq.$userId").firstOrNull()
        }
    }

    suspend fun submit(appId: String, rating: Int, notes: String): AppResult<Review> {
        if (rating !in 1..AppConfig.MAX_RATING) {
            return AppResult.Failure(StoreError.Validation(R.string.error_rating_range))
        }
        val session = auth.ensureSession()
        if (session is AppResult.Failure) return session
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())

        val result = safeApiCall {
            api.reviewsApi.create(ReviewInsert(appId = appId, userId = userId, rating = rating, notes = notes.trim()))
        }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> result.data.firstOrNull()
                ?.let { AppResult.Success(it) }
                ?: AppResult.Failure(StoreError.Unknown())
        }
    }
}
