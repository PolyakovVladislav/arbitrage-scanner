package dev.poliakov.arbitrage

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.poliakov.arbitrage.app.App
import dev.poliakov.arbitrage.app.di.desktopKoinModules
import org.koin.core.context.startKoin
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Properties

private val filenameDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")

private fun loadVersionProperties() {
    val stream = object {}.javaClass.getResourceAsStream("/version.properties") ?: return
    val props = Properties()
    stream.use { props.load(it) }
    props.stringPropertyNames().forEach { key ->
        System.setProperty(key, props.getProperty(key))
    }
}

private fun appVersion(): String = System.getProperty("app.version") ?: "unknown"

private fun writeCrashToFile(exception: Throwable) {
    val logsDir = File("logs")
    val crashesDir = File(logsDir, "crashes")
    if (!crashesDir.exists()) crashesDir.mkdirs()

    val timestamp = LocalDateTime.now().format(filenameDateFormatter)
    val crashFile = File(crashesDir, "crash_${appVersion()}_$timestamp.log")
    crashFile.appendText(exception.stackTraceToString() + System.lineSeparator())
}

fun main() {
    loadVersionProperties()

    Thread.setDefaultUncaughtExceptionHandler { _, e ->
        e.printStackTrace()
        writeCrashToFile(e)
    }

    startKoin {
        modules(desktopKoinModules)
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Arbitrage",
            state = rememberWindowState(width = 1200.dp, height = 800.dp),
            icon = painterResource("icon.png")
        ) {
            App()
        }
    }
}
