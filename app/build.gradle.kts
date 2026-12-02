import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "fr.arichard.upupup"
    // 36 for the Android 16 Live Updates APIs (promoted ongoing notifications).
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.firhaanali.wakerep"
        minSdk = 26
        targetSdk = 34
        versionCode = 20
        versionName = "1.19"

        // ML Kit's native pose library is ~20 MB per ABI: ship real-phone ABIs only.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    // Optional release signing: reads keystore.properties at the repo root when present.
    val keystoreProps = rootProject.file("keystore.properties")
    if (keystoreProps.isFile) {
        val props = Properties().apply { keystoreProps.inputStream().use { load(it) } }
        signingConfigs {
            create("release") {
                storeFile = rootProject.file(props.getProperty("storeFile").removePrefix("../"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 drops the unused parts of AppCompat/Material/Kotlin (most of the APK) and
            // the resources only they referenced. Names are kept (see proguard-rules.pro).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    // The app is translated in English and French only: drop the libraries' other
    // translations, which would only ever show up as stray words in an English UI.
    androidResources {
        localeFilters += listOf("en", "fr")
    }

    // Compressed .so in the APK (extracted at install): one APK for GitHub releases stays
    // under the 25 MB download budget, at the cost of a larger installed size.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // 1.17+: NotificationCompat support for Live Updates (setRequestPromotedOngoing).
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    // Squat mission: on-device pose detection (bundled model, no network) on the front camera.
    // CameraX 1.5.x: 1.7.0 needs Kotlin 2.2 metadata, the project is on 2.0.21.
    implementation("com.google.mlkit:pose-detection:18.0.0-beta5")
    implementation("androidx.camera:camera-camera2:1.5.3")
    implementation("androidx.camera:camera-lifecycle:1.5.3")
    implementation("androidx.camera:camera-view:1.5.3")
    // MlKitAnalyzer: landmarks straight in PreviewView coordinates (rotation, mirror, crop).
    implementation("androidx.camera:camera-mlkit-vision:1.5.3")
    testImplementation("junit:junit:4.13.2")
    // Real org.json implementation for unit tests (the android.jar one is stubbed).
    testImplementation("org.json:json:20240303")
}
