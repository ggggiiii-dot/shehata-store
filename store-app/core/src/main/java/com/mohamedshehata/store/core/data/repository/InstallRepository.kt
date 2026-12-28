package com.mohamedshehata.store.core.data.repository

import android.os.Build
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.InstallUpsert
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.result.AppResult

/** تسجيل نسخة المتجر على الجهاز، لأرقام لوحة الإدارة فقط. */
class InstallRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager,
    /** اسم إصدار تطبيق المتجر كما يقرأه النظام من الحزمة المثبّتة. */
    private val appVersionName: String
) {

    suspend fun register(): AppResult<Unit> {
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Success(Unit)
        return safeApiCall {
            api.installsApi.register(
                InstallUpsert(
                    userId = userId,
                    appVersion = appVersionName,
                    deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                    sdkInt = Build.VERSION.SDK_INT
                )
            )
        }
    }
}
