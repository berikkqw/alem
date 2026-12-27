import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Google Maps кілті (міндетті емес): local.properties ішіне MAPS_API_KEY=... деп жазылады.
// Кілт болмаса, қосымша Google Maps-ті WebView арқылы көрсетеді.
val mapsKey: String = Properties().run {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
    getProperty("MAPS_API_KEY", "").trim()
}

android {
    namespace = "kz.afisha.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "kz.afisha.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "2.1"
        manifestPlaceholders["MAPS_API_KEY"] = mapsKey
        buildConfigField("boolean", "HAS_MAPS_KEY", "${mapsKey.isNotEmpty()}")
    }
    buildTypes {
        release {
            isMinifyEnabled = false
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
        buildConfig = true
    }
    lint {
        abortOnError = false
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.work.runtime)
    implementation(libs.zxing.embedded)
    implementation(libs.coil.compose)
    implementation(libs.play.maps)

    testImplementation(libs.junit)
    testImplementation(libs.json)
}
