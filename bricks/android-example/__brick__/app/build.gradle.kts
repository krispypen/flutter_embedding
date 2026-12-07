plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "{{exampleAndroidPackageName}}"
    compileSdk = 36
    ndkVersion = "27.0.12077973"

    defaultConfig {
        applicationId = "{{exampleAndroidPackageName}}"
        minSdk = 24
        targetSdk = 36

        versionCode = (project.findProperty("projVersionCode") as? String)?.toInt() ?: 1
        versionName = (project.findProperty("projVersionName") as? String) ?: "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        // used by Compose example patch bricks (e.g. example_module's android-compose)
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.10.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    // Jetpack Compose, for Compose example patch bricks: host the Flutter fragment with AndroidFragment
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment.compose)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    // Start Flutter dependencies
    debugImplementation("{{{androidPackage}}}:flutter_debug:{{flutterModuleVersion}}")
    //add("profileImplementation", "{{{androidPackage}}}:flutter_profile:{{flutterModuleVersion}}")
    releaseImplementation("{{{androidPackage}}}:flutter_release:{{flutterModuleVersion}}")
    // End Flutter dependencies
}
