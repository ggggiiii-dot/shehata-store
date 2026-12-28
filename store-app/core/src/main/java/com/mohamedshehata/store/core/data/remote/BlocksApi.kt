package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.BlockedUser
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/** جسم حظر مستخدم من صفحة مطوّر. */
@Serializable
data class BlockInsert(
    @SerialName("developer_id") val developerId: String,
    @SerialName("blocked_user_id") val blockedUserId: String,
    val label: String = ""
)

/** حظر المستخدمين من صفحة مطوّر (حظر يخص الصفحة، وليس المتجر كله). */
interface BlocksApi {

    @GET("rest/v1/page_blocks")
    suspend fun list(
        @Query("developer_id") developerIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): List<BlockedUser>

    @POST("rest/v1/page_blocks")
    suspend fun block(
        @Body body: BlockInsert,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @DELETE("rest/v1/page_blocks")
    suspend fun unblock(
        @Query("developer_id") developerIdFilter: String,
        @Query("blocked_user_id") userFilter: String
    )
}
