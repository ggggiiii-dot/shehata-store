package com.mohamedshehata.store.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.result.AppResult

/**
 * مهمة دورية تقرأ إشعارات التحديثات من Supabase وتعرضها كإشعارات نظام.
 * تُشغَّل كل 6 ساعات (أقل تكرار يسمح به WorkManager هو 15 دقيقة)،
 * وأيضًا عند فتح التطبيق — هذا حل مجاني بلا FCM ولا حساب Firebase.
 */
class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = AppContainerProvider.container
        if (container.sessionManager.cached() == null) container.sessionManager.restore()
        return when (val result = container.notificationRepository.newNotifications()) {
            is AppResult.Failure -> Result.retry()
            is AppResult.Success -> {
                result.data.forEach { container.notificationHelper.showUpdate(it) }
                if (result.data.isNotEmpty()) container.notificationRepository.markAllSeen()
                Result.success()
            }
        }
    }
}
