import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

val sharedModuleVersion = "1.3.0"
version = sharedModuleVersion

android {
    namespace = "dev.poliakov.arbitrage.shared"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
        create("staging") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
    }
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                // Koin
                implementation(libs.koin.core)

                // Serialization
                implementation(libs.kotlinx.serialization.json)

                // Coroutines
                implementation(libs.kotlinx.coroutines.core)

                // DateTime
                implementation(libs.datetime)

                // SQLDelight
                implementation(libs.sqldelight.runtime)
                implementation(libs.sqldelight.coroutines.extensions)

                // DataStore
                implementation(libs.datastore.core)
                implementation(libs.datastore.core.okio)
                implementation(libs.datastore.preferences.core)

                // OkHttp (common)
                implementation(libs.okhttp)

                // Gate API
                implementation(libs.api.gate)
            }
        }

        val androidMain by getting {
            dependencies {
                // SQLDelight Android driver
                implementation(libs.sqldelight.android.driver)

                // Timber for logging
                implementation(libs.timber)

                // Firebase
                implementation(project.dependencies.platform(libs.firebase.bom))
                implementation(libs.firebase.config)
                implementation(libs.firebase.firestore)

                // Koin Android
                implementation(libs.koin.android)

                // WorkManager
                implementation(libs.androidx.work.runtime)
            }
        }

        val jvmMain by getting {
            dependencies {
                // SQLDelight JVM driver for desktop
                implementation(libs.sqldelight.sqlite.driver)
            }
        }

        val jvmTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}

sqldelight {
    databases {
        create("Database") {
            packageName.set("dev.poliakov.arbitrage.app.data.dataBase")
        }
    }
}
