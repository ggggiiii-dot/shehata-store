package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** إبلاغ عن صفحة مطوّر، يصل إلى الأدمن فقط. */
@Serializable
data class ReportItem(
    val id: String = "",
    @SerialName("developer_id") val developerId: String = "",
    @SerialName("reporter_id") val reporterId: String? = null,
    val reason: String = "",
    val details: String? = null,
    val status: String = STATUS_OPEN,
    @SerialName("created_at") val createdAt: String? = null,
    val developer: Developer? = null
) {
    companion object {
        const val STATUS_OPEN = "open"
        const val STATUS_REVIEWED = "reviewed"
        const val STATUS_DISMISSED = "dismissed"
    }
}
