
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")

    // Firebase
    id("com.google.gms.google-services")
}

// Recupera a chave armazenada nos GitHub Secrets.
val keystoreBase64 = System.getenv("JARVIS_KEYSTORE_BASE64")

val keystoreFile = rootProject.file("app/jarvis-release.jks")

if (!keystoreBase64.isNullOrBlank()) {
    keystoreFile.parentFile.mkdirs()
    keystoreFile.writeBytes(
        Base64.getDecoder().decode(keystoreBase64)
    )
}

android {
    namespace = "br.com.jarvis"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.jarvis"
        minSdk = 26
        targetSdk = 36

        versionCode = 2
        versionName = "0.2.0"
    }

    signingConfigs {
        create("release") {
            storeFile = keystoreFile
            storePassword = System.getenv("JARVIS_STORE_PASSWORD") ?: ""
            keyAlias = "jarvis"
            keyPassword = System.getenv("JARVIS_KEY_PASSWORD") ?: ""
            storeType = "JKS"
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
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
    implementation(platform("androidx.compose:compose-bom:2026.05.01"))

    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.core:core-ktx:1.17.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-ai")

    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("com.google.firebase:firebase-appcheck-debug")
}
