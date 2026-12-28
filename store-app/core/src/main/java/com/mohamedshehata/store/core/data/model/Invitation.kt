package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** دعوة من مطوّر إلى صفحته، تُفتح داخل المتجر برابط. */
@Serializable
data class Invitation(
    val id: String = "",
    @SerialName("developer_id") val developerId: String = "",
    val code: String = "",
    @SerialName("max_uses") val maxUses: Int = 0,
    val uses: Int = 0,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
