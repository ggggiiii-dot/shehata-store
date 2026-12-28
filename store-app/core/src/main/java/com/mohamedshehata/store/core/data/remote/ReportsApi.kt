package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.ReportItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/** جسم إرسال إبلاغ عن صفحة. */
@Serializable
data class ReportInsert(
    @SerialName("developer_id") val developerId: String,
    @SerialName("reporter_id") val reporterId: String,
    val reason: String,
    val details: String = ""
)

/** تعديل حالة الإبلاغ (للأدمن فقط بحسب RLS). */
@Serializable
data class ReportStatusUpdate(val status: String)

/** الإبلاغات عن الصفحات: إنشاء للجميع، وقراءة وتعديل للأدمن فقط. */
interface ReportsApi {

    @POST("rest/v1/reports")
    suspend fun create(
        @Body body: ReportInsert,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<ReportItem>

    @GET("rest/v1/reports")
    suspend fun list(
        @Query("select") select: String = "*",
        @Query("status") statusFilter: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): List<ReportItem>

    @PATCH("rest/v1/reports")
    suspend fun updateStatus(
        @Query("id") idFilter: String,
        @Body body: ReportStatusUpdate,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<ReportItem>
}
