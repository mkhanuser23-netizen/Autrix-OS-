import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.autrix"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.autrix.launcher"
        minSdk = 26
        targetSdk = 36
        // CI builds an older-numbered copy (-PautrixVersionName=0.0.1) to test updating from inside the app.
        versionCode = (findProperty("autrixVersionCode") as String?)?.toInt() ?: 4
        versionName = (findProperty("autrixVersionName") as String?) ?: "0.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Assistant backend (see backend/README.md). Empty means only on-device commands work.
        // No AI API key is ever built into the app.
        buildConfigField("String", "AUTRIX_BACKEND_URL", "\"${(project.findProperty("autrix.backendUrl") ?: "").toString()}\"")
        buildConfigField("String", "AUTRIX_DEVICE_TOKEN", "\"${(project.findProperty("autrix.deviceToken") ?: "").toString()}\"")
        // Whether this build declares notification access (needed to show what is playing).
        buildConfigField("boolean", "MEDIA_ACCESS", "true")
    }

    // Release signing comes from the environment (never from the repo):
    // AUTRIX_KEYSTORE, AUTRIX_KEYSTORE_PASSWORD, AUTRIX_KEY_ALIAS, AUTRIX_KEY_PASSWORD.
    val keystorePath = System.getenv("AUTRIX_KEYSTORE")
    signingConfigs {
        // Test builds (debug) use a key that is committed on purpose and is NOT secret, so every
        // test build installs over the previous one. Never use it for a store or production release.
        getByName("debug") {
            storeFile = file("autrix-test.keystore")
            storePassword = "autrix-test"
            keyAlias = "autrix-test"
            keyPassword = "autrix-test"
        }
        if (keystorePath != null && file(keystorePath).exists()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("AUTRIX_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("AUTRIX_KEY_ALIAS")
                keyPassword = System.getenv("AUTRIX_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Installable edition for downloads from the web. Google Play Protect blocks web-installed
        // apps that declare notification access, so this build leaves it out (src/sideload removes
        // the listener) and says so in the media panel. Release-optimised, signed with the public
        // test key so it installs over earlier test builds.
        create("sideload") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            buildConfigField("boolean", "MEDIA_ACCESS", "false")
        }
    }
    sourceSets.getByName("sideload").baselineProfiles.srcDir("src/release/generated/baselineProfiles")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:design"))
    implementation(project(":core:data"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.osmdroid)
    implementation(libs.androidx.profileinstaller)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    baselineProfile(project(":baselineprofile"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.compose.ui.test.accessibility)
}

// Measured startup profiles are generated by hand on a head unit (see baselineprofile/), never
// during a normal build, so CI and release builds need no device.
baselineProfile {
    automaticGenerationDuringBuild = false
}
