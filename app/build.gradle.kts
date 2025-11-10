import java.util.Properties

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.appmobile"
    compileSdk = 36 // Встановлюємо версію SDK

    defaultConfig {
        applicationId = "com.example.appmobile"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val resolvedMapsKey = localProperties.getProperty("MAPS_API_KEY")?.takeIf { it.isNotBlank() }
        resValue("string", "google_maps_key", resolvedMapsKey ?: "YOUR_API_KEY_HERE")
        buildConfigField("boolean", "HAS_GOOGLE_MAPS_KEY", (resolvedMapsKey != null).toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx) // Додаткові бібліотеки для Android
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.play.services.fitness)
    implementation(libs.play.services.maps)
    implementation(libs.androidx.recyclerview)

    testImplementation(libs.junit) // Тестування
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
