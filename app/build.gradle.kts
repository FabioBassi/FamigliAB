import com.android.build.api.dsl.ApplicationExtension

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization")
}

extensions.configure<ApplicationExtension> { //old "android{...}"
    namespace = "com.fabiobassi.famigliab"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.fabiobassi.famigliab"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Sign with debug key so local release builds can be deployed directly from Android Studio
            // and keep signature parity with :wear for Wearable Data Layer sync
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.compose.ui.text.google.fonts)

    // ✅ Use only one Compose BOM (it handles all Compose versions)
    implementation(platform(libs.androidx.compose.bom))

    // 🎨 Jetpack Compose + Material 3
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.compose.ui.text)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // 🧩 Activity + Lifecycle Compose
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // 🧭 Navigation (optional but useful)
    implementation(libs.androidx.navigation.compose)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Security Crypto
    implementation(libs.androidx.security.crypto)
    
    // Biometric & Fragment (modern FragmentActivity for 32-bit ActivityResultRegistry requestCodes)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment.ktx)

    // Kotlinx Serialization
    implementation(libs.kotlinx.serialization.json)

    // kotlin-csv
    implementation(libs.kotlin.csv.jvm)

    implementation(libs.colorpicker.compose)

    // Glance for App Widgets
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    // Wearable Data Layer Sync
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}