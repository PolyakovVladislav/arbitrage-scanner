package dev.poliakov.arbitrage.app.data.dataSource.impl.requestController

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CopyOnWriteArrayList

open class RequestController<R>(
    private val context: String? = null,
    private val requestLimits: List<RequestLimit>,
    private val requestTimeout: Long,
    private val throttleTime: Long
) {

    private fun getTimeoutMessage(callContext: String? = null): String {
        val ctx = callContext ?: context
        return "Timeout waiting for request" + (ctx?.let { " [$it]" } ?: "")
    }

    class RequestLimit(
        val period: Int,
        val maxRequestsPerPeriod: Int
    )

    private val requestList = CopyOnWriteArrayList<Long>()
    private var backOffFinishTimestamp = 0L

    private val maxIndex: Int
    private val maxRequestListSize: Int
    private val clearRequestListFirstIndex: Int

    init {
        val maxRequestsPerPeriod =
            requestLimits.maxBy { it.maxRequestsPerPeriod }.maxRequestsPerPeriod

        maxIndex = requestLimits.maxBy { it.maxRequestsPerPeriod }.maxRequestsPerPeriod - 1

        maxRequestListSize = when (maxRequestsPerPeriod) {
            in 0..30 -> 60
            else -> maxRequestsPerPeriod * 2
        }

        clearRequestListFirstIndex = when (maxRequestsPerPeriod) {
            in 0..30 -> 45
            else -> (maxRequestsPerPeriod * 1.5).toInt()
        }
    }

    fun backOff(timeout: Long) {
        backOffFinishTimestamp = System.currentTimeMillis() + timeout
    }

    /**
     * @param callContext Optional context for this specific call (e.g. endpoint name).
     *                   When a controller serves multiple endpoints, pass the endpoint name here.
     *                   Used in timeout error message. Falls back to controller's context if null.
     */
    open suspend fun execute(
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        callContext: String? = null,
        request: suspend () -> R
    ): R {
        return withTimeoutOrNull(requestTimeout) {
            while (isRequestLimitReached()) {
                delay(throttleTime)
            }
            requestList.add(0, System.currentTimeMillis())
            withContext(dispatcher) {
                request()
            }
        } ?: throw Exception(getTimeoutMessage(callContext))
    }

    /**
     * @param callContext Optional context for this specific call (e.g. endpoint name).
     *                   When a controller serves multiple endpoints, pass the endpoint name here.
     *                   Used in timeout error message. Falls back to controller's context if null.
     */
    open suspend fun executeSafe(
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        onError: suspend (Throwable) -> R? = { null },
        callContext: String? = null,
        request: suspend () -> R,
    ): R? {
        return withTimeoutOrNull(requestTimeout) {
            while (isRequestLimitReached()) {
                delay(throttleTime)
            }
            requestList.add(0, System.currentTimeMillis())
            withContext(dispatcher) {
                try {
                    return@withContext request()
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    onError(t)
                    return@withContext null
                }
            }
        } ?: throw Exception(getTimeoutMessage(callContext))
    }

    private fun isRequestLimitReached(): Boolean {
        val now = System.currentTimeMillis()
        if (now < backOffFinishTimestamp) return true

        val longestPeriod = requestLimits.maxBy { it.period }.period
        val globalCutoff = now - longestPeriod
        requestList.removeIf { it < globalCutoff }

        if (requestList.size >= maxRequestListSize) {
            requestList.removeIf {
                requestList.slice(clearRequestListFirstIndex..requestList.lastIndex).contains(it)
            }
        }

        for (requestLimit in requestLimits) {
            val cutoff = now - requestLimit.period
            var countInWindow = 0
            for (ts in requestList) {
                if (ts >= cutoff) {
                    countInWindow++
                    if (countInWindow >= requestLimit.maxRequestsPerPeriod) {
                        return true
                    }
                }
            }
        }

        return false
    }
}
