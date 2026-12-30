/**
 * Signing data comes only from Gradle properties outside the repository (~/.gradle/gradle.properties).
 * Without them the release build stays unsigned.
 */
val signing = listOf("STORE_FILE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
    .associateWith { providers.gradleProperty("NEUNERLEI_$it").orNull }
val canSign = signing.values.none { it.isNullOrBlank() }

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "de.linuxundich.neunerlei"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "de.linuxundich.neunerlei"
        // Android 14+: nur Versionen mit Sicherheitsupdates
        minSdk = 34
        targetSdk = 37
        val version = providers.gradleProperty("NEUNERLEI_VERSION").get()
        versionName = version
        versionCode = version.split('.').map(String::toInt).let { (a, b, c) -> a * 10_000 + b * 100 + c }
    }

    signingConfigs {
        if (canSign) create("release") {
            storeFile = file(signing.getValue("STORE_FILE")!!)
            storePassword = signing.getValue("STORE_PASSWORD")
            keyAlias = signing.getValue("KEY_ALIAS")
            keyPassword = signing.getValue("KEY_PASSWORD")
            enableV1Signing = false
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            // -PdebugSuffix=.test: Testfassung neben der installierten Debug-App, deren Spiele unberührt bleiben
            applicationIdSuffix = providers.gradleProperty("debugSuffix").getOrElse(".debug")
            versionNameSuffix = "-debug"
        }
        release {
            if (canSign) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
}
