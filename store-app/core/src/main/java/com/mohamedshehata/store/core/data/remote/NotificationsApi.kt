package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.StoreNotification
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * إشعارات التحديثات. تُقرأ بالاستقصاء الدوري:
 * كل ما أُنشئ بعد آخر وقت رآه الجهاز، ومن صفحات يتابعها المستخدم فقط.
 */
interface NotificationsApi {

    @GET("rest/v1/notifications")
    suspend fun since(
        @Query("created_at") createdAfterFilter: String,
        @Query("developer_id") developerIdInFilter: String? = null,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50
    ): List<StoreNotification>
}
