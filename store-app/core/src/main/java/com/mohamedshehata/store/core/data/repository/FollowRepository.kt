package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.FollowerInsert
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import retrofit2.HttpException

/**
 * متابعة الصفحات. المتابعة هي أساس إشعارات التحديث وعدّاد المتابعين.
 * الزائر يستطيع المتابعة بجلسة مجهولة.
 */
class FollowRepository(
    private val api: ApiClient,
    private val auth: AuthRepository,
    private val sessionManager: SessionManager
) {

    suspend fun isFollowing(developerId: String): AppResult<Boolean> {
        val userId = sessionManager.cached()?.userId ?: return AppResult.Success(false)
        return safeApiCall {
            api.followsApi.isFollowing("eq.$developerId", "eq.$userId").isNotEmpty()
        }
    }

    suspend fun follow(developerId: String): AppResult<Unit> {
        val session = auth.ensureSession()
        if (session is AppResult.Failure) return session
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return try {
            api.followsApi.follow(FollowerInsert(developerId, userId))
            AppResult.Success(Unit)
        } catch (error: HttpException) {
            // 409 = متابعة موجودة بالفعل؛ نعتبرها نجاحًا.
            if (error.code() == 409) AppResult.Success(Unit)
            else AppResult.Failure(com.mohamedshehata.store.core.error.SupabaseErrorMapper.map(error))
        } catch (error: Exception) {
            AppResult.Failure(StoreError.from(error))
        }
    }

    suspend fun unfollow(developerId: String): AppResult<Unit> {
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return safeApiCall { api.followsApi.unfollow("eq.$developerId", "eq.$userId") }
    }

    /** الصفحات التي أتابعها: تُستخدم لتصفية الإشعارات. */
    suspend fun followedDeveloperIds(): AppResult<List<String>> {
        val userId = sessionManager.cached()?.userId ?: return AppResult.Success(emptyList())
        return safeApiCall {
            api.followsApi.myFollows("eq.$userId").map { it.developerId }.distinct()
        }
    }
}
