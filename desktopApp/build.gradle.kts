import org.jetbrains.compose.desktop.application.dsl.TargetFormat

evaluationDependsOn(":shared")

val desktopAppVersion = "1.2.0"
val sharedModuleVersion = project(":shared").version.toString()
version = "$desktopAppVersion+shared.$sharedModuleVersion"

plugins {
    kotlin("jvm")
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

val generateVersionProps by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/version-resources")
    outputs.dir(outputDir)
    doLast {
        val dir = outputDir.get().asFile
        dir.mkdirs()
        File(dir, "version.properties").writeText(
            "app.version=$version\nshared.version=$sharedModuleVersion\n"
        )
    }
}

sourceSets.main {
    resources.srcDir(generateVersionProps.map { it.outputs.files.singleFile })
}

compose.desktop {
    application {
        mainClass = "dev.poliakov.arbitrage.MainKt"

        nativeDistributions {
            modules("java.sql", "java.naming")
            targetFormats(
                TargetFormat.Exe, // Windows
                TargetFormat.Dmg  // macOS
            )
            packageName = "Arbitrage"
            packageVersion = desktopAppVersion
            description = "Arbitrage — crypto scanner"
            vendor = "poliakov.dev"

            macOS {
                bundleID = "dev.poliakov.arbitrage"
                dockName = "Arbitrage"
            }

            windows {
                dirChooser = true
                menuGroup = "Arbitrage"
                iconFile.set(project.file("icon.ico"))
            }
        }
    }
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation(libs.koin.core)
    implementation(libs.navigation.compose.mpp)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.datetime)
    implementation(libs.vico.multiplatform)

    // Keep runtime compatible with shared/commonMain datetime API.
    constraints {
        implementation(libs.datetime.strict)
        implementation(libs.datetime.jvm.strict)
    }

    // sqlite-jdbc brings slf4j-api only; add a simple backend for desktop logs.
    runtimeOnly(libs.slf4j.simple)
}
