// وحدة core: لا تحتوي واجهات خاصة بتطبيق واحد، بل البيانات والمنطق والمكونات العامة.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.compiler)
}

// قراءة خاصية من gradle.properties مع قيمة احتياطية فارغة.
fun prop(name: String): String = (project.findProperty(name) as String?) ?: ""

android {
    namespace = "com.mohamedshehata.store.core"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")

        // هذه القيم تُقرأ في وقت البناء من gradle.properties
        buildConfigField("String", "SUPABASE_URL", "\"${prop("supabaseUrl")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${prop("supabaseAnonKey")}\"")
        buildConfigField("String", "GITHUB_OWNER", "\"${prop("githubOwner")}\"")
        buildConfigField("String", "GITHUB_REPO", "\"${prop("githubRepo")}\"")
        buildConfigField("String", "STORE_HOST", "\"${prop("storeHost")}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    api(libs.androidx.core.ktx)
    api(libs.kotlinx.coroutines.android)
    api(libs.kotlinx.serialization.json)
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.foundation)
    api(libs.compose.material3)
    api(libs.compose.ui.tooling.preview)
    api(libs.androidx.lifecycle.runtime.compose)
    api(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.coil.compose)

    debugImplementation(libs.compose.ui.tooling)
}
