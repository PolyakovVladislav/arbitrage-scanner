package dev.poliakov.arbitrage.log

// Expect declarations for platform-specific logging
expect val isDebugBuild: Boolean

expect inline fun logDebug(message: () -> String)
expect inline fun logDebug(tag: String, message: () -> String)
expect fun logError(message: String)
expect fun logError(tag: String, message: String)
expect fun logError(exception: Throwable)
expect fun logError(tag: String, message: String, exception: Throwable)
expect fun logError(tag: String, exception: Throwable)
expect fun logRelease(message: String)
expect fun logRelease(tag: String, message: String)


