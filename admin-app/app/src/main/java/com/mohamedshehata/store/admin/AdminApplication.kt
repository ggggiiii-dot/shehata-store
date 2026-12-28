package com.mohamedshehata.store.admin

import android.app.Application
import com.mohamedshehata.store.core.di.AppContainerProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** نفس حاوية التبعيات المشتركة، لأن تطبيق الإدارة يستخدم وحدات المتجر نفسها. */
class AdminApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AppContainerProvider.init(this)
        appScope.launch { AppContainerProvider.container.bootstrap() }
    }
}
