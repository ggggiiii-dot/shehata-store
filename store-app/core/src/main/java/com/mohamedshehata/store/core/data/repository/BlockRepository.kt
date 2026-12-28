package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.data.model.BlockedUser
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.BlockInsert
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult

/**
 * حظر مستخدم من صفحة مطوّر.
 * الحظر يمنع المستخدم من التقييم والإبلاغ ومتابعة تلك الصفحة فقط، وRLS هي التي تنفّذه.
 */
class BlockRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager
) {

    suspend fun list(): AppResult<List<BlockedUser>> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return safeApiCall { api.blocksApi.list("eq.$developerId") }
    }

    suspend fun block(userId: String, label: String): AppResult<Unit> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return safeApiCall {
            api.blocksApi.block(BlockInsert(developerId, userId, label.trim()))
        }
    }

    suspend fun unblock(userId: String): AppResult<Unit> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return safeApiCall { api.blocksApi.unblock("eq.$developerId", "eq.$userId") }
    }
}
