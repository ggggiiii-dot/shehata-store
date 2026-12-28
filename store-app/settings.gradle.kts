// جذر مشروع تطبيق المتجر.
// الوحدات:
//   :app            واجهة التشغيل، التنقل الأعلى، موارد التطبيق (الاسم، الأيقونة، الروابط العميقة)
//   :core           البيانات والمنطق المشترك: الشبكة، الجلسة، النماذج، التثبيت، الإشعارات، مكونات الواجهة العامة
//   :feature-store  شاشات المتجر: الزائر والمطور
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "StoreApp"
include(":app")
include(":core")
include(":feature-store")
