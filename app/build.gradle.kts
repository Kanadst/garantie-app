plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Jede Version, die GitHub baut, bekommt eine höhere Nummer,
// damit sich die App am Handy einfach "drüber" aktualisieren lässt.
val buildNummer = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "at.kanadst.garantie"
    compileSdk = 35

    defaultConfig {
        applicationId = "at.kanadst.garantie"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNummer
        versionName = "1.0.$buildNummer"
    }

    // Fester Signaturschlüssel: Nur mit immer demselben Schlüssel lassen sich
    // Updates installieren, ohne dass die Daten am Handy verloren gehen.
    signingConfigs {
        create("garantie") {
            storeFile = file("garantie-app.jks")
            storePassword = "garantie-app"
            keyAlias = "garantie"
            keyPassword = "garantie-app"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("garantie")
        }
        debug {
            signingConfig = signingConfigs.getByName("garantie")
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
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    implementation("io.coil-kt:coil-compose:2.7.0")

    // Texterkennung direkt am Handy (offline, kostenlos, Modell steckt in der App)
    implementation("com.google.mlkit:text-recognition:16.0.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
}
