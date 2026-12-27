import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Подпись: keystore/signing.properties (локально, в git не попадает) или переменные окружения (GitHub Actions)
val signingProps = Properties().apply {
    val f = rootProject.file("keystore/signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(key: String, env: String): String? = System.getenv(env) ?: signingProps.getProperty(key)

android {
    namespace = "by.kucha.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "by.kucha.app"
        minSdk = 31          // Android 12
        targetSdk = 36
        versionCode = 32
        versionName = "2.32"

        // Нативные библиотеки только для arm64-v8a
        ndk { abiFilters += "arm64-v8a" }

        // Репозиторий GitHub для обновлений, например "alex/Kucha" (задаётся в gradle.properties)
        val repo = (project.findProperty("kucha.updateRepo") as String?).orEmpty()
        buildConfigField("String", "UPDATE_REPO", "\"$repo\"")
    }

    signingConfigs {
        val storePath = signingValue("storeFile", "KEYSTORE_FILE")
        if (storePath != null) {
            create("alex") {
                storeFile = rootProject.file(
                    if (storePath.startsWith("/") || storePath.startsWith("keystore/")) storePath else "keystore/$storePath"
                )
                storeType = "PKCS12"
                storePassword = signingValue("storePassword", "KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "KEY_PASSWORD") ?: storePassword
            }
        }
    }

    buildTypes {
        release {
            // R8 включён по умолчанию; -Pnominify отключает (для слабых машин)
            val minify = !project.hasProperty("nominify")
            isMinifyEnabled = minify
            isShrinkResources = minify
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("alex") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
        optIn.add("androidx.compose.foundation.ExperimentalFoundationApi")
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.10.00")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.5.0-alpha18") // Material 3 Expressive API
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("com.google.zxing:core:3.5.3") // QR-код на листе «Поделиться»
    debugImplementation("androidx.compose.ui:ui-tooling")
}
