import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Runs on a connected head unit (Android 9+), never in CI:
//   ./gradlew :app:generateReleaseBaselineProfile   -> measured startup profile
//   ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest -> startup and scroll timings
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.autrix.baselineprofile"
    compileSdk = 36
    defaultConfig {
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    targetProjectPath = ":app"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

baselineProfile {
    // Use the head unit plugged in over adb.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
