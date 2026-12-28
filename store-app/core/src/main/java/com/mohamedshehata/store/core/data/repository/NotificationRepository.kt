package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.data.model.StoreNotification
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.result.AppResult
import com.mohamedshehata.store.core.util.IsoTime

/**
 * إشعارات التحديثات بالاستقصاء الدوري (polling).
 * نقرأ ما أُنشئ بعد آخر وقت شاهده الجهاز، ومن الصفحات التي يتابعها المستخدم فقط.
 */
class NotificationRepository(
    private val api: ApiClient,
    private val follows: FollowRepository,
    private val sessionManager: SessionManager
) {

    suspend fun newNotifications(): AppResult<List<StoreNotification>> {
        val followed = follows.followedDeveloperIds()
        if (followed is AppResult.Failure) return followed
        val ids = (followed as AppResult.Success).data
        if (ids.isEmpty()) return AppResult.Success(emptyList())

        val lastSeen = sessionManager.lastNotificationSeenOnce()
        val since = if (lastSeen <= 0L) {
            IsoTime.epochToIso(System.currentTimeMillis() - DAY_MILLIS)
        } else {
            IsoTime.epochToIso(lastSeen)
        }

        val inFilter = "in.(${ids.joinToString(",")})"
        return safeApiCall {
            api.notificationsApi.since(createdAfterFilter = "gt.$since", developerIdInFilter = inFilter)
        }
    }

    suspend fun markAllSeen() {
        sessionManager.setLastNotificationSeenAt(System.currentTimeMillis())
    }

    private companion object {
        const val DAY_MILLIS = 24 * 60 * 60 * 1000L
    }
}
