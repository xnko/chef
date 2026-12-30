import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The version for everyone: `-Ppublic`, see publish.ps1. Its key lives outside the repository.
val isPublic = providers.gradleProperty("public").isPresent
val keyFolder = rootDir.resolve("../../keys")

android {
    namespace = "app.chef.cook"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "app.chef.cook"
        minSdk = 31
        targetSdk = 36
        versionCode = 5
        versionName = "0.5"
        // The vision model runs on 64-bit phones only. x86_64 is for the emulator.
        ndk { abiFilters += if (isPublic) listOf("arm64-v8a") else listOf("arm64-v8a", "x86_64") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    signingConfigs {
        if (isPublic) create("public") {
            val saved = Properties().apply { keyFolder.resolve("chef-release.properties").inputStream().use(::load) }
            storeFile = keyFolder.resolve(saved.getProperty("storeFile"))
            storePassword = saved.getProperty("password")
            keyAlias = saved.getProperty("alias")
            keyPassword = saved.getProperty("password")
        }
    }
    buildTypes {
        // The one to install: several times smoother than debug. While developing it is signed with this
        // computer's debug key, so either can replace the other.
        release { signingConfig = signingConfigs.getByName(if (isPublic) "public" else "debug") }
    }
    buildFeatures { compose = true }
    // The vision model travels inside the app. See README.md for where it comes from.
    sourceSets["main"].assets.directories.add("../models")
    androidResources { noCompress += "litertlm" }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.maxParallelForks = 4 }
    }
}

dependencies {
    implementation(project(":engine"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.litertlm.android)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.robolectric)
    debugImplementation(libs.compose.ui.test.manifest)
}
