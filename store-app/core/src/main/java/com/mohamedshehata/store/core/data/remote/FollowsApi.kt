package com.mohamedshehata.store.core.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/** صف جدول page_followers. */
@Serializable
data class FollowerRow(
    @SerialName("developer_id") val developerId: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class FollowerInsert(
    @SerialName("developer_id") val developerId: String,
    @SerialName("user_id") val userId: String
)

/** متابعة الصفحات: أساس إشعارات التحديث، وعدّاد متابعي كل صفحة. */
interface FollowsApi {

    @GET("rest/v1/page_followers")
    suspend fun isFollowing(
        @Query("developer_id") developerIdFilter: String,
        @Query("user_id") userFilter: String,
        @Query("select") select: String = "developer_id"
    ): List<FollowerRow>

    @GET("rest/v1/page_followers")
    suspend fun myFollows(
        @Query("user_id") userFilter: String,
        @Query("select") select: String = "developer_id",
        @Query("limit") limit: Int = 500
    ): List<FollowerRow>

    @POST("rest/v1/page_followers")
    suspend fun follow(
        @Body body: FollowerInsert,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @DELETE("rest/v1/page_followers")
    suspend fun unfollow(
        @Query("developer_id") developerIdFilter: String,
        @Query("user_id") userFilter: String
    )
}
