package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** تقييم تطبيق: من 1 إلى 10 مع ملاحظات اختيارية. */
@Serializable
data class Review(
    val id: String = "",
    @SerialName("app_id") val appId: String = "",
    @SerialName("user_id") val userId: String = "",
    val rating: Int = 0,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("reviewer_label") val reviewerLabel: String? = null
)
