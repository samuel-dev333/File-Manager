plugins {
    id("com.android.application")
}

android {
    namespace = "com.samuel.filemanager"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.samuel.filemanager"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        ndk {
            abiFilters += listOf(
                "armeabi-v7a",
                "arm64-v8a",
                "x86",
                "x86_64"
            )
        }
    }

    // Deliberately no ABI splits: the build produces one APK.
    // Native dependencies, when added, must provide all four ABIs above.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("dev.rikka.shizuku:api:13.1.5")
}
