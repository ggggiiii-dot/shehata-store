package com.mohamedshehata.store.core.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.session.Session
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * نقطة واحدة لبناء عميل الشبكة وكل واجهات Supabase.
 * لا تُنشأ نسخة ثانية في أي مكان آخر، حتى تبقى الترويسات والمهل موحّدة.
 */
class ApiClient(
    sessionProvider: () -> Session?,
    enableLogging: Boolean,
    val refresher: SessionRefresher
) {

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthHeaderInterceptor(AppConfig.supabaseAnonKey, sessionProvider, refresher))
        .apply {
            if (enableLogging) {
                // في نسخة التطوير فقط: سجل مختصر، وبلا ترويسات المصادقة.
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                        redactHeader("Authorization")
                        redactHeader("apikey")
                    }
                )
            }
        }
        .connectTimeout(AppConfig.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(AppConfig.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        // الرفع قد يستغرق وقتًا أطول من قراءة عادية
        .writeTimeout(5, TimeUnit.MINUTES)
        .callTimeout(10, TimeUnit.MINUTES)
        .retryOnConnectionFailure(true)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("${AppConfig.supabaseUrl}/")
        .client(httpClient)
        .addConverterFactory(SupabaseJson.asConverterFactory("application/json".toMediaType()))
        .build()

    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    val profilesApi: ProfilesApi by lazy { retrofit.create(ProfilesApi::class.java) }
    val appsApi: AppsApi by lazy { retrofit.create(AppsApi::class.java) }
    val reviewsApi: ReviewsApi by lazy { retrofit.create(ReviewsApi::class.java) }
    val reportsApi: ReportsApi by lazy { retrofit.create(ReportsApi::class.java) }
    val followsApi: FollowsApi by lazy { retrofit.create(FollowsApi::class.java) }
    val blocksApi: BlocksApi by lazy { retrofit.create(BlocksApi::class.java) }
    val invitationsApi: InvitationsApi by lazy { retrofit.create(InvitationsApi::class.java) }
    val notificationsApi: NotificationsApi by lazy { retrofit.create(NotificationsApi::class.java) }
    val installsApi: InstallsApi by lazy { retrofit.create(InstallsApi::class.java) }
    val statsApi: StatsApi by lazy { retrofit.create(StatsApi::class.java) }
    val publishApi: PublishApi by lazy { retrofit.create(PublishApi::class.java) }
    val versionsApi: VersionsApi by lazy { retrofit.create(VersionsApi::class.java) }
}
