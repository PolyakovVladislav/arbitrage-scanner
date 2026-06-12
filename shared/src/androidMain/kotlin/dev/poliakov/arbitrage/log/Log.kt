package dev.poliakov.arbitrage.log

import dev.poliakov.arbitrage.shared.BuildConfig
import timber.log.Timber

@PublishedApi
internal const val mainTag = "AppTag"

actual val isDebugBuild: Boolean = BuildConfig.DEBUG

actual inline fun logDebug(message: () -> String) {
    if (isDebugBuild) Timber.tag(mainTag).d(message())
}

actual inline fun logDebug(tag: String, message: () -> String) {
    if (isDebugBuild) Timber.tag("$mainTag/$tag").d(message())
}

actual fun logError(message: String) {
    Timber.tag(mainTag).e(message)
}

actual fun logError(tag: String, message: String) {
    Timber.tag("$mainTag/$tag").e(message)
}

actual fun logError(exception: Throwable) {
    Timber.tag(mainTag).e(exception)
}

actual fun logError(tag: String, message: String, exception: Throwable) {
    Timber.tag("$mainTag/$tag").e(exception, message)
}

actual fun logError(tag: String, exception: Throwable) {
    Timber.tag("$mainTag/$tag").e(exception)
}

actual fun logRelease(message: String) {
    Timber.tag(mainTag).i(message)
}

actual fun logRelease(tag: String, message: String) {
    Timber.tag("$mainTag/$tag").i(message)
}


