package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.session.Session
import okhttp3.Interceptor
import okhttp3.Response

/**
 * يضيف ترويسات Supabase لكل طلب:
 *  - apikey: المفتاح العام دائمًا.
 *  - Authorization: توكن المستخدم الحالي إن وُجد.
 * الجلسة تُقرأ من مزوّد لحظي حتى لا نحتاج إعادة بناء عميل الشبكة عند تغيّر المستخدم.
 */
class AuthHeaderInterceptor(
    private val anonKey: String,
    private val sessionProvider: () -> Session?,
    private val refresher: SessionRefresher
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()
            .header("apikey", anonKey)
            .header("x-client-info", "shehata-store-android")

        val path = original.url.encodedPath
        val isLogin = path.endsWith("/auth/v1/token") || path.endsWith("/auth/v1/signup")
        if (!isLogin && sessionProvider() != null) {
            val token = refresher.fresh()?.accessToken
            if (token != null) builder.header("Authorization", "Bearer $token")
        }
        return chain.proceed(builder.build())
    }
}
