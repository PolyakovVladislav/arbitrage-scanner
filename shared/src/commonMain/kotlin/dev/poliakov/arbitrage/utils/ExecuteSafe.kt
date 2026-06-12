package dev.poliakov.arbitrage.utils

import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CancellationException

// Platform-agnostic version without logging
inline fun <T> executeSafe(isLoading: Boolean = false, block: () -> T): DataResult<T> =
    try {
        if (isLoading) {
            DataResult.Loading(
                block(),
                System.currentTimeMillis()
            )
        } else {
            DataResult.Success(
                block(),
                System.currentTimeMillis()
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        DataResult.Error(e)
    }

inline fun <T> executeSafeWithLogging(
    isLoading: Boolean = false,
    tag: String,
    block: () -> T
): DataResult<T> =
    try {
        if (isLoading) {
            DataResult.Loading(
                block(),
                System.currentTimeMillis()
            )
        } else {
            DataResult.Success(
                block(),
                System.currentTimeMillis()
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logError(tag, e)
        DataResult.Error(e)
    }


