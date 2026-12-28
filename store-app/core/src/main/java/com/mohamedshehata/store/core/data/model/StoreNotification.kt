package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * إشعار لمتابعي صفحة مطوّر عند إصدار تحديث.
 * يُقرأ من جدول notifications بالاستقصاء الدوري (polling) عبر WorkManager.
 */
@Serializable
data class StoreNotification(
    val id: String = "",
    @SerialName("developer_id") val developerId: String = "",
    @SerialName("app_id") val appId: String? = null,
    val title: String = "",
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("app_name") val appName: String? = null
)
