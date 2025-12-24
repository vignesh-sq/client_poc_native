plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.client_poc_native"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.client_poc_native"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        compose = true
    }
}

dependencies {
    // Flutter AAR from local libs folder
//    implementation(files("libs/flutter_release-1.0.aar"))
    implementation(fileTree("libs") {
        include("*.aar")
    })
    // Permission Handler AAR from local libs folder (required by flutter_release)
//    implementation(files("libs/permission_handler_android_release-1.0.aar"))


    // Flutter embedding dependency (required by flutter_release and permission_handler AARs)
    implementation("io.flutter:flutter_embedding_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")

    // Flutter native libraries (required for libflutter.so)
    implementation("io.flutter:armeabi_v7a_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")
    implementation("io.flutter:arm64_v8a_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")
    implementation("io.flutter:x86_64_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")
    implementation(libs.androidx.core.ktx)
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
