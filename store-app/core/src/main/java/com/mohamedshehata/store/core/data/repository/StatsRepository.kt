package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.data.model.DeveloperStats
import com.mohamedshehata.store.core.data.model.StoreStats
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult

/** إحصائيات صفحة المطوّر، وأرقام المتجر الكلية للأدمن. */
class StatsRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager
) {

    suspend fun myStats(): AppResult<DeveloperStats> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return developerStats(developerId)
    }

    suspend fun developerStats(developerId: String): AppResult<DeveloperStats> =
        safeApiCall { api.statsApi.developerStats("eq.$developerId").firstOrNull() ?: DeveloperStats() }

    suspend fun storeStats(): AppResult<StoreStats> = safeApiCall { api.statsApi.storeStats() }
}
