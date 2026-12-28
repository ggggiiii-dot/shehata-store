package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** إحصائيات صفحة المطوّر كما تظهر في لوحته. */
@Serializable
data class DeveloperStats(
    @SerialName("followers_count") val followersCount: Int = 0,
    @SerialName("apps_count") val appsCount: Int = 0,
    @SerialName("downloads_total") val downloadsTotal: Long = 0,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0
)

/** إحصائيات تطبيق واحد. */
@Serializable
data class AppStats(
    @SerialName("app_id") val appId: String = "",
    @SerialName("download_count") val downloadCount: Long = 0,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0
)
