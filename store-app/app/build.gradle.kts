import java.util.Properties

// وحدة تطبيق المتجر: نقطة التشغيل فقط، وكل المنطق في :core و :feature-store.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

fun prop(name: String): String = (project.findProperty(name) as String?) ?: ""

// توقيع الـAPK: يُقرأ من keystore.properties إن وُجد (يُستخدم في GitHub Actions)،
// وإلا يُبنى بتوقيع debug. الملف غير مرفوع للمستودع.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}

android {
    namespace = "com.mohamedshehata.store"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mohamedshehata.store"
        minSdk = 26
        targetSdk = 35
        versionCode = prop("storeVersionCode").ifBlank { "1" }.toInt()
        versionName = prop("storeVersionName").ifBlank { "1.0.0" }

        // يُستخدم في AndroidManifest للروابط العميقة
        manifestPlaceholders["storeHost"] = prop("storeHost")
        manifestPlaceholders["storeRepo"] = prop("githubRepo")
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = !project.hasProperty("noMinify")
            isShrinkResources = !project.hasProperty("noMinify")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystoreProps.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
        }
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
    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":feature-store"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    debugImplementation(libs.compose.ui.tooling)
}
