import java.util.Properties

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun readReleaseProp(key: String): String =
    keystoreProps.getProperty(key)
        ?: localProps.getProperty(key)
        ?: System.getenv(key)
        ?: ""

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.fitcast.cuacagaya"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "app.project.kelompokgaul"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val weatherApiKey = localProps.getProperty("WEATHER_API_KEY", "").trim().trim('"')
        buildConfigField("String", "WEATHER_API_KEY", "\"$weatherApiKey\"")

        val googleWebClientId = localProps.getProperty("GOOGLE_WEB_CLIENT_ID", "").trim().trim('"')
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")

        val geminiApiKey = localProps.getProperty("GEMINI_API_KEY", "").trim().trim('"')
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    val releaseStorePath = readReleaseProp("RELEASE_STORE_FILE").trim()
    val releaseStoreFileObj = releaseStorePath.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
    val hasReleaseSigning = releaseStoreFileObj != null &&
        releaseStoreFileObj.exists() &&
        readReleaseProp("RELEASE_STORE_PASSWORD").isNotBlank() &&
        readReleaseProp("RELEASE_KEY_ALIAS").isNotBlank() &&
        readReleaseProp("RELEASE_KEY_PASSWORD").isNotBlank()

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = releaseStoreFileObj
                storePassword = readReleaseProp("RELEASE_STORE_PASSWORD")
                keyAlias = readReleaseProp("RELEASE_KEY_ALIAS")
                keyPassword = readReleaseProp("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Navigation & Material Icons Extended
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Room Database (Lokal) & DataStore Preferences
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    // Firebase Auth, Crashlytics & Credential Manager (Google Sign-In)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.crashlytics)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    // Networking (OpenWeatherMap API)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    // Image Loading (Tampilkan foto baju lokal dengan mulus)
    implementation(libs.coil.compose)

    // Auto Color Extraction, EXIF Orientation & ML Kit Background Removal
    implementation(libs.androidx.palette.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.mlkit.subject.segmentation)

    // GPS Location & Background Notification
    implementation(libs.play.services.location)
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
