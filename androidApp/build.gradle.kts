import org.jetbrains.kotlin.gradle.dsl.JvmTarget

evaluationDependsOn(":shared")

val androidAppVersion = "v1.2.0"
val sharedModuleVersion = project(":shared").version.toString()

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.crashlytics)
    alias(libs.plugins.google.services)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dev.poliakov.arbitrage"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.poliakov.arbitrage"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "$androidAppVersion+shared.$sharedModuleVersion"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            buildConfigField("Boolean", "IS_STAGING", "false")
            buildConfigField("Boolean", "ENABLE_FIREBASE_LOGGING", "false")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("Boolean", "IS_STAGING", "false")
            buildConfigField("Boolean", "ENABLE_FIREBASE_LOGGING", "true")
        }
        create("staging") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            buildConfigField("Boolean", "IS_STAGING", "true")
            buildConfigField("Boolean", "ENABLE_FIREBASE_LOGGING", "false")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }
    buildFeatures {
        buildConfig = true
        compose = true
        viewBinding = true
    }
}

afterEvaluate {
    tasks.matching { it.name == "uploadCrashlyticsMappingFileStaging" }.configureEach {
        enabled = false
    }
}

dependencies {
    // Shared module
    implementation(project(":shared"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui.iconsExtended)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.config)
    implementation(libs.firebase.firestore)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.datetime)
    implementation(libs.json)

    // koin
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.koin.androidx.workmanager)

    // navigation
    implementation(libs.navigation.compose)
    implementation(libs.navigation.ktx)

    //Work
    implementation(libs.androidx.work.runtime)

    implementation(libs.timber)

    implementation(libs.api.gate)

    implementation(libs.philjay.mpandroidchart)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

//    debugImplementation(libs.leakcanary.android)
}


