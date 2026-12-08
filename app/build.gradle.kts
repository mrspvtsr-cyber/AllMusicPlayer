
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

    namespace = "com.allmusic.player"

    compileSdk = 36

    defaultConfig {
        applicationId = "com.allmusic.player"

        minSdk = 23

        targetSdk = 35

        versionCode = 3
        versionName = "2.1"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
implementation(
        platform("androidx.compose:compose-bom:2024.09.03")
    )

    implementation("androidx.activity:activity-compose:1.9.2")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    implementation(
        "androidx.compose.material3:material3"
    )

    implementation(
        "androidx.media3:media3-exoplayer:1.4.1"
    )

    implementation(
        "androidx.media3:media3-common:1.4.1"
    )

    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0"
    )
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.12.0")

    implementation("androidx.compose.ui:ui:1.9.4")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.9.4")

    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-common:1.8.0")
    implementation("androidx.media3:media3-ui:1.8.0")

    debugImplementation(
        "androidx.compose.ui:ui-tooling:1.9.4"
    )
}
