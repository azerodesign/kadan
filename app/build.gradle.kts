plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.azerostudio.kadan"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.azerostudio.kadan"
        minSdk = 26
        targetSdk = 34
        versionCode = 40
        versionName = "1.9.11"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }


    signingConfigs {
        create("stable") {
            // Tanda tangan permanen (fix 2026-12-22): keystore dari GitHub
            // Secrets, sama di semua build CI -> update in-app tidak bentrok
            // tanda tangan lagi. Tanpa env (build lokal), fallback debug biasa.
            val ksPath = System.getenv("KADAN_KEYSTORE_PATH")
            if (ksPath != null) {
                storeFile = file(ksPath)
                storePassword = System.getenv("KADAN_KEYSTORE_PASSWORD")
                keyAlias = "kadan"
                keyPassword = System.getenv("KADAN_KEYSTORE_PASSWORD")
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // Debug APK is the v1 test artefact: no minification, fast install.
            isMinifyEnabled = false
            if (System.getenv("KADAN_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    // Material 3 Expressive ONLY. Never add androidx.compose.material (M2).
    implementation(libs.androidx.material3)
    // v1.4 motion (AnimatedVisibility + spring/tween specs in ui/theme/Motion.kt).
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)
    // No WorkManager in v1: reminders use AlarmManager (see ReminderScheduler.kt).
    ksp(libs.androidx.room.compiler)
}
