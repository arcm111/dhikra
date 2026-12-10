plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The Google Maps key (for the satellite map that sets a place's wall), from local.properties —
// never committed. Without one, that map is offered as unavailable; the OpenStreetMap one works.
val mapsApiKey: String = rootProject.file("local.properties").takeIf { it.exists() }
    ?.readLines()?.firstOrNull { it.trim().startsWith("MAPS_API_KEY=") }
    ?.substringAfter("=")?.trim().orEmpty()

android {
    namespace = "io.github.arcm111.dhikra"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.arcm111.dhikra"
        minSdk = 24
        targetSdk = 37
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["mapsApiKey"] = mapsApiKey
    }

    buildTypes {
        // The debug build is an app of its own ("Dhikra Debug"), so it can sit beside the signed
        // release on the same phone.
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        // Adhan computes with kotlinx-datetime, which uses java.time: desugared below API 26.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    // Prayer times, calculated on the device.
    implementation(libs.adhan)
    // The qibla compass: Google's fused orientation first, where Play services are there.
    implementation(libs.play.services.location)
    // Setting a place's wall on a satellite map (Google Maps; needs MAPS_API_KEY in local.properties).
    implementation(libs.maps.compose)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    // Real org.json implementation for JVM unit tests (the Android stub throws).
    testImplementation(libs.json.org)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
