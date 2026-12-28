package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** أرقام المتجر الكلية، تُعرض في لوحة الإدارة. تُحسب في قاعدة البيانات بدالة admin_stats. */
@Serializable
data class StoreStats(
    @SerialName("developers_count") val developersCount: Int = 0,
    @SerialName("apps_count") val appsCount: Int = 0,
    @SerialName("pending_apps_count") val pendingAppsCount: Int = 0,
    @SerialName("downloads_total") val downloadsTotal: Long = 0,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("open_reports_count") val openReportsCount: Int = 0,
    @SerialName("installs_count") val installsCount: Int = 0
)
