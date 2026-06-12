package dev.poliakov.arbitrage.app.data.dataSource.impl.requestController

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

open class CachedRequestController<R>(
    context: String? = null,
    requestLimits: List<RequestLimit>,
    requestTimeout: Long,
    throttleTime: Long
) : RequestController<R>(
    context,
    requestLimits,
    requestTimeout,
    throttleTime
) {

    var cache: R? = null
        private set

    var cacheTimestamp = 0L
        private set

    suspend fun execute(allowedAge: Long, request: () -> R): R {
        if (cache != null && System.currentTimeMillis() - cacheTimestamp < allowedAge) {
            return cache!!
        }
        return execute(request)
    }

    suspend fun execute(request: suspend () -> R): R =
        execute(Dispatchers.IO, null, request)

    override suspend fun execute(
        dispatcher: CoroutineDispatcher,
        callContext: String?,
        request: suspend () -> R
    ): R {
        cache = super.execute(dispatcher, callContext, request)
        cacheTimestamp = System.currentTimeMillis()
        return cache!!
    }

    override suspend fun executeSafe(
        dispatcher: CoroutineDispatcher,
        onError: suspend (Throwable) -> R?,
        callContext: String?,
        request: suspend () -> R,
    ): R? {
        cache = super.executeSafe(dispatcher, onError, callContext, request)
        cacheTimestamp = System.currentTimeMillis()
        return cache!!
    }

    suspend fun executeSafe(
        allowedAge: Long,
        onError: (Throwable) -> R?,
        request: suspend () -> R
    ): R? {
        if (cache != null && System.currentTimeMillis() - cacheTimestamp < allowedAge) {
            return cache!!
        }
        return executeSafe(Dispatchers.IO, { onError(it) }, null, request)
    }

    suspend fun executeSafe(
        onError: suspend (Throwable) -> R? = { null },
        callContext: String? = null,
        request: suspend () -> R
    ): R? = executeSafe(Dispatchers.IO, onError, callContext, request)
}