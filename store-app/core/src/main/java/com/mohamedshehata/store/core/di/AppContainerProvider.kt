package com.mohamedshehata.store.core.di

import android.content.Context

/**
 * وصول عام إلى الحاوية من الأماكن التي لا تستطيع أخذ معاملات (مثل Worker).
 * تُهيّأ مرة واحدة في Application.onCreate.
 */
object AppContainerProvider {

    @Volatile
    lateinit var container: AppContainer
        private set

    fun init(context: Context) {
        if (!::container.isInitialized) {
            synchronized(this) {
                if (!::container.isInitialized) {
                    container = AppContainer(context)
                }
            }
        }
    }
}
