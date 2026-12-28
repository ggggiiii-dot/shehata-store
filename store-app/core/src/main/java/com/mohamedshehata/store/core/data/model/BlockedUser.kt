package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * مستخدم محظور من صفحة مطوّر: لا يستطيع التقييم ولا الإبلاغ ولا متابعة الصفحة.
 * الحظر يخص صفحة المطوّر فقط، وليس المتجر كله.
 */
@Serializable
data class BlockedUser(
    val id: String = "",
    @SerialName("developer_id") val developerId: String = "",
    @SerialName("blocked_user_id") val blockedUserId: String = "",
    val label: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
