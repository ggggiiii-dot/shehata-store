package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.DeveloperStats
import com.mohamedshehata.store.core.data.model.StoreStats
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/** إحصائيات: عامة للصفحات، وكلية للأدمن. */
interface StatsApi {

    @GET("rest/v1/public_developer_stats")
    suspend fun developerStats(@Query("developer_id") developerIdFilter: String): List<DeveloperStats>

    /** تُرفض في قاعدة البيانات لغير الأدمن (فحص is_admin داخل الدالة). */
    @POST("rest/v1/rpc/admin_stats")
    suspend fun storeStats(): StoreStats
}
