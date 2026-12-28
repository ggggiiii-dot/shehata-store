package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.Invitation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/** جسم إنشاء دعوة. الكود يُولَّد في قاعدة البيانات لضمان عدم تكراره. */
@Serializable
data class InvitationInsert(
    // أسماء المعاملات يجب أن تطابق أسماء معاملات دالة create_invitation في قاعدة البيانات
    @SerialName("p_developer_id") val developerId: String,
    @SerialName("p_max_uses") val maxUses: Int = 1,
    @SerialName("p_expires_in_days") val expiresInDays: Int = 30
)

/** دعوات المطوّر: تُنشأ وتُقرأ من صاحب الصفحة فقط. */
@Serializable
data class RedeemRequest(@SerialName("p_code") val code: String)

interface InvitationsApi {

    @POST("rest/v1/rpc/redeem_invitation")
    suspend fun redeem(@Body body: RedeemRequest): String

    @GET("rest/v1/invitations")
    suspend fun list(
        @Query("developer_id") developerIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): List<Invitation>

    @POST("rest/v1/rpc/create_invitation")
    suspend fun create(
        @Body body: InvitationInsert,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<Invitation>
}
