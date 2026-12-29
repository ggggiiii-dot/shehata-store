package com.mohamedshehata.store.core.config

import com.mohamedshehata.store.core.BuildConfig

/**
 * إعدادات ثابتة تُقرأ من gradle.properties وقت البناء.
 * كل عنوان أو مفتاح يُقرأ من مكان واحد حتى يسهل تغييره.
 */
object AppConfig {

    /**
     * عنوان مشروع Supabase، بلا شرطة مائلة في النهاية.
     * لو لم يُضبط بعد (قيمة فارغة) نستخدم عنوانًا غير صالح لكنه صحيح شكليًا،
     * حتى يفتح التطبيق ويعرض رسالة عربية بدل أن يتوقف عند الإقلاع.
     */
    val supabaseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/')
        .ifBlank { "https://not-configured.invalid" }

    /** هل ضُبط المشروع؟ تُستخدم لعرض رسالة إعداد واضحة بدل خطأ شبكة عام. */
    val isConfigured: Boolean = supabaseUrl.isNotBlank() &&
        !supabaseUrl.contains("YOUR-PROJECT") &&
        !supabaseUrl.contains("not-configured") &&
        BuildConfig.SUPABASE_ANON_KEY.isNotBlank() &&
        !BuildConfig.SUPABASE_ANON_KEY.startsWith("YOUR-")

    /** المفتاح العام (anon). آمن للعرض لأنه محمي بسياسات RLS. */
    val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY

    val githubOwner: String = BuildConfig.GITHUB_OWNER
    val githubRepo: String = BuildConfig.GITHUB_REPO

    /** نطاق GitHub Pages الذي يحمل الفهرس وروابط المتجر. */
    val storeHost: String = BuildConfig.STORE_HOST

    /** رابط فهرس F-Droid المنشور على Pages. */
    val indexUrl: String = "https://$storeHost/$githubRepo/fdroid/repo/index-v1.json"

    /** رابط صفحة مطوّر عامة. */
    fun pageUrl(username: String): String = "https://$storeHost/$githubRepo/p/$username"

    /** رابط صفحة تطبيق عامة. */
    fun appUrl(appId: String): String = "https://$storeHost/$githubRepo/a/$appId"

    /** رابط مخطط خاص يعمل داخل التطبيق فقط. */
    fun appDeepLink(appId: String): String = "shehata-store://app/$appId"

    fun pageDeepLink(username: String): String = "shehata-store://page/$username"

    /** مهلة الشبكة الافتراضية بالثواني. */
    const val NETWORK_TIMEOUT_SECONDS: Long = 30

    /**
     * أقصى حجم مسموح لملف APK عند الرفع، مقيس فعليًا على الخطة المجانية:
     * ملف 45 ميجا يرفع في ~17 ثانية، وملف 50 ميجا يرفضه حاجز Supabase (502) قبل أن تصل الدالة لردّها.
     * لذلك السقف 45 ميجا، ويُفحص في التطبيق قبل إرسال أي بايت.
     */
    const val MAX_APK_MB: Int = 45

    /** نفس السقف بالبايت، يُستخدم في فحص حجم الملف قبل الرفع. */
    const val MAX_APK_BYTES: Long = MAX_APK_MB * 1024L * 1024L

    /** حد التقييم الأعلى (من 10) كما في المواصفات. */
    const val MAX_RATING: Int = 10
}
