package dev.poliakov.arbitrage.log

import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@PublishedApi
internal const val mainTag = "AppTag"

actual val isDebugBuild: Boolean = true

@PublishedApi
internal fun formatTag(tag: String): String = "$mainTag/$tag"

private val filenameDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
private val lineDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")

@PublishedApi
internal object SessionFileLogger {
    private val appVersion: String = System.getProperty("app.version") ?: "unknown"
    private val sessionStartedAt: String = LocalDateTime.now().format(filenameDateFormatter)
    private val sessionLogFile: File by lazy {
        val logsDir = File("logs")
        if (!logsDir.exists()) logsDir.mkdirs()
        File(logsDir, "session_${appVersion}_$sessionStartedAt.log")
    }

    @Synchronized
    fun append(level: String, tag: String, message: String) {
        val time = LocalDateTime.now().format(lineDateFormatter)
        sessionLogFile.appendText("[$time] $level/$tag: $message${System.lineSeparator()}")
    }
}

actual inline fun logDebug(message: () -> String) {
    if (isDebugBuild) {
        val text = message()
        val line = "D/$mainTag: $text"
        println(line)
        SessionFileLogger.append("D", mainTag, text)
    }
}

actual inline fun logDebug(tag: String, message: () -> String) {
    if (isDebugBuild) {
        val text = message()
        val fullTag = formatTag(tag)
        val line = "D/$fullTag: $text"
        println(line)
        SessionFileLogger.append("D", fullTag, text)
    }
}

actual fun logError(message: String) {
    val line = "E/$mainTag: $message"
    println(line)
    SessionFileLogger.append("E", mainTag, message)
}

actual fun logError(tag: String, message: String) {
    val fullTag = formatTag(tag)
    val line = "E/$fullTag: $message"
    println(line)
    SessionFileLogger.append("E", fullTag, message)
}

actual fun logError(exception: Throwable) {
    val msg = exception.message ?: "Unknown error"
    val line = "E/$mainTag: $msg"
    println(line)
    SessionFileLogger.append("E", mainTag, "$msg | ${exception.stackTraceToString()}")
    exception.printStackTrace()
}

actual fun logError(tag: String, message: String, exception: Throwable) {
    val fullTag = formatTag(tag)
    val msg = exception.message ?: "Unknown error"
    val line = "E/$fullTag: $message | $msg"
    println(line)
    SessionFileLogger.append("E", fullTag, "$message | $msg | ${exception.stackTraceToString()}")
    exception.printStackTrace()
}

actual fun logError(tag: String, exception: Throwable) {
    val fullTag = formatTag(tag)
    val msg = exception.message ?: "Unknown error"
    val line = "E/$fullTag: $msg"
    println(line)
    SessionFileLogger.append("E", fullTag, "$msg | ${exception.stackTraceToString()}")
    exception.printStackTrace()
}

actual fun logRelease(message: String) {
    val line = "I/$mainTag: $message"
    println(line)
    SessionFileLogger.append("I", mainTag, message)
}

actual fun logRelease(tag: String, message: String) {
    val fullTag = formatTag(tag)
    val line = "I/$fullTag: $message"
    println(line)
    SessionFileLogger.append("I", fullTag, message)
}
