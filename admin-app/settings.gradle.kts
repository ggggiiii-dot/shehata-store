// جذر مشروع تطبيق إدارة المتجر.
// :app هو تطبيق الإدارة، ويستخدم نفس وحدتي :core و :feature-store من مشروع تطبيق المتجر
// حتى لا يتكرر الكود ولا يختلف سلوك المتجر بين التطبيقين.
// شرط ذلك أن يبقى المجلدان store-app و admin-app في مجلد أب واحد (كما هما في الأرشيف).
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
rootProject.name = "AdminApp"
include(":app")
include(":core")
include(":feature-store")
project(":core").projectDir = file("../store-app/core")
project(":feature-store").projectDir = file("../store-app/feature-store")
