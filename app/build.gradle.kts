plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.azerostudio.kadan"
    compileSdk = 37
    buildToolsVersion = "37.0.0"
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.azerostudio.kadan"
        minSdk = 26
        targetSdk = 34
        val key = providers.environmentVariable("SUPABASE_PUBLISHABLE_KEY").orNull.orEmpty()
        require(key.isEmpty() || key.matches(Regex("sb_publishable_[A-Za-z0-9_-]{16,128}")))
        buildConfigField("String", "COMMUNITY_KEY", "\"$key\"")
        versionCode = 93
        buildConfigField("boolean","IDENTITY_ENABLED",providers.gradleProperty("identityEnabled").orNull?.toBooleanStrictOrNull()?.toString() ?: "false")
        buildConfigField("boolean","ECOSYSTEM_ENABLED",providers.gradleProperty("ecosystemEnabled").orNull?.toBooleanStrictOrNull()?.toString() ?: "false")
        buildConfigField("boolean","LEAGUE_ENABLED",providers.gradleProperty("leagueEnabled").orNull?.toBooleanStrictOrNull()?.toString() ?: "false")
        versionName = "3.2.4-snapshot.7"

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
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (System.getenv("KADAN_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
        debug {
            // v2.0.2 (owner: "Kadan kaya nge-lag"): APK yang diinstal
            // owner memang hasil assembleDebug dari CI, dan build
            // debuggable tanpa R8 itu penyebab lag Compose paling
            // besar (ART + runtime Compose jalan mode debug).
            // Jadi varian debug dibuat setara release: tidak
            // debuggable, R8 + shrink resources aktif. Nama artefak
            // dan tanda tangan stabil tidak berubah, update in-app
            // tetap jalan. Konsekuensi: tidak bisa di-attach
            // debugger/profiler — memang tidak pernah dipakai.
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (System.getenv("KADAN_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("stable")
            }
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

    // Test harness: Robolectric unit/screenshot tests run on the JVM
    // (no emulator). Resources must be visible to Robolectric, and
    // screenshot PNGs land in app/build/screenshots for CI artifacts.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Roborazzi tanpa gradle plugin: record mode harus
                // dinyalakan eksplisit, kalau tidak captureRoboImage
                // tidak menulis file apa pun (0 bytes, ketahuan di CI).
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty(
                    "kadan.screenshots.dir",
                    layout.buildDirectory.dir("screenshots").get().asFile.absolutePath
                )
            }
        }
    }

    packaging {
        // Keep a single updater APK for all existing ABIs. Android extracts these
        // libraries at install time, reducing the over-the-air download size.
        jniLibs.useLegacyPackaging = true
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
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
    // v3.2.2: Lottie lokal (res/raw), tanpa streaming/WebView.
    implementation("com.airbnb.android:lottie-compose:6.6.7")
    // No WorkManager in v1: reminders use AlarmManager (see ReminderScheduler.kt).
    ksp(libs.androidx.room.compiler)

    // Test harness only — nothing here ships in the APK.
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.test.core.ktx) // ApplicationProvider + ActivityScenario (launch + ledger test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

