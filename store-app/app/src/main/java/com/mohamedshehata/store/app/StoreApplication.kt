package com.mohamedshehata.store.app

import android.app.Application
import com.mohamedshehata.store.core.di.AppContainerProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * نقطة بدء التطبيق: نبني الحاوية مرة واحدة، ثم نستعيد الجلسة ونسجّل الجهاز
 * في الخلفية حتى لا تتأخر أول شاشة.
 */
class StoreApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AppContainerProvider.init(this)
        appScope.launch { AppContainerProvider.container.bootstrap() }
    }
}
