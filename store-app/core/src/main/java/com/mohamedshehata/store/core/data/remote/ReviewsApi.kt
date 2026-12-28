package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.Review
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/** جسم إنشاء تقييم. user_id يُملأ من الجلسة، وRLS تتحقق أنه صاحب الجلسة. */
@Serializable
data class ReviewInsert(
    @SerialName("app_id") val appId: String,
    @SerialName("user_id") val userId: String,
    val rating: Int,
    val notes: String = ""
)

/** تقييمات التطبيقات: قراءة للجميع، وكتابة لصاحب الجلسة فقط. */
interface ReviewsApi {

    @GET("rest/v1/reviews")
    suspend fun listForApp(
        @Query("app_id") appIdFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): List<Review>

    @GET("rest/v1/reviews")
    suspend fun myReviewForApp(
        @Query("app_id") appIdFilter: String,
        @Query("user_id") userFilter: String
    ): List<Review>

    @POST("rest/v1/reviews")
    suspend fun create(
        @Body body: ReviewInsert,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<Review>
}
