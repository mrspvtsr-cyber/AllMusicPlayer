
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.allmusic.player"

    compileSdk = 36

    defaultConfig {
        applicationId = "com.allmusic.player"

        minSdk = 23
        targetSdk = 35

        versionCode = 3
        versionName = "2.1"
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
    }
}

dependencies {

    // Compose
    implementation(
        platform("androidx.compose:compose-bom:2024.09.03")
    )
    implementation("androidx.media3:media3-session:1.4.1")

    implementation("androidx.activity:activity-compose:1.9.2")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    implementation("androidx.compose.material3:material3")

    // Media3 Audio Engine
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-common:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")

    // Android Core
    implementation("androidx.core:core-ktx:1.13.1")

    // Coroutines
    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0"
    )

    // Debug
    debugImplementation(
        "androidx.compose.ui:ui-tooling"
    )
}
