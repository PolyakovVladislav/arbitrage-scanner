package dev.poliakov.arbitrage.app.data.dataSource.impl.requestController

import dev.poliakov.arbitrage.app.data.api.models.binance.ApiResponse
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(ExperimentalAtomicApi::class)
class BinanceRequestController(
    var weightLimit: Int,
    private var period: String,
    private val requestTimeout: Long,
    private val throttleTime: Long
) {
    companion object {
        const val EXCHANGE_INFORMATION_REQUEST_WEIGHT = 1
        const val MARKET_PRICE_REQUEST_WEIGHT = 10
        const val ORDER_BOOK_TICKERS_WEIGHT = 5
        const val TICKERS_24_HOURS_WEIGHT = 1
        fun getOrderBookDepthRequestWeight(limit: Int): Int {
            return when (limit) {
                in 1..50 -> 2
                in 51..100 -> 5
                in 101..500 -> 10
                in 501..1000 -> 20
                else -> 20
            }
        }

        fun getPremiumIndexKlineRequestWeight(limit: Int): Int {
            return when (limit) {
                in 1 until 100 -> 1          // [1, 100)
                in 100 until 500 -> 2        // [100, 500)
                in 500..1000 -> 5            // [500, 1000]
                else -> 10                   // > 1000
            }
        }

    }

    private val tag = "BinanceRequestController"
    private val latestWeightUsed: AtomicInteger = AtomicInteger(0)
    private val latestWeightUsedTimestamp = AtomicLong(0L)

    /**
     * @param endpoint Optional endpoint name for timeout error message (e.g. "getMarkPrices").
     *                 When a controller serves multiple endpoints, pass the endpoint name here.
     */
    suspend fun execute(
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        requestWeight: Int,
        endpoint: String? = null,
        request: suspend () -> ApiResponse<Any>
    ): ApiResponse<Any> {
        val timeoutMsg = "Timeout waiting for request [Binance${endpoint?.let { "/$it" } ?: ""}]"
        return withTimeoutOrNull(requestTimeout) {
            while (isRequestLimitReached(requestWeight)) {
                delay(throttleTime)
            }
            val result = withContext(dispatcher) { request() }
            updateLatestWeightUsed(result)
            return@withTimeoutOrNull result
        } ?: throw Exception(timeoutMsg)
    }

    /**
     * @param endpoint Optional endpoint name for timeout error message (e.g. "getMarkPrices").
     *                 When a controller serves multiple endpoints, pass the endpoint name here.
     */
    suspend fun executeSafe(
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        onError: suspend (Throwable) -> ApiResponse<Any>? = { null },
        requestWeight: Int,
        endpoint: String? = null,
        request: suspend () -> ApiResponse<Any>,
    ): ApiResponse<Any> {
        val timeoutMsg = "Timeout waiting for request [Binance${endpoint?.let { "/$it" } ?: ""}]"
        return withTimeoutOrNull(requestTimeout) {
            while (isRequestLimitReached(requestWeight)) {
                delay(throttleTime)
            }
            try {
                val result = withContext(dispatcher) { request() }
                updateLatestWeightUsed(result)
                return@withTimeoutOrNull result
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                onError(t)
                return@withTimeoutOrNull null
            }
        } ?: throw Exception(timeoutMsg)
    }

    private fun isRequestLimitReached(requestWeight: Int): Boolean {
        return if (latestWeightUsed.get() + requestWeight > weightLimit) {
            isPeriodFinished(parseBinancePeriodToMillis(period))
        } else {
            false
        }
    }

    private fun isPeriodFinished(periodMillis: Long): Boolean {
        if (periodMillis <= 0L) throw IllegalArgumentException("Invalid period: $periodMillis")
        val lastTs = latestWeightUsedTimestamp.load()

        val now = getCurrentTimestamp()

        val lastWindowStart = (lastTs / periodMillis) * periodMillis
        val currentWindowStart = (now / periodMillis) * periodMillis

        return currentWindowStart > lastWindowStart
    }

    private fun parseBinancePeriodToMillis(stringPeriod: String): Long {
        if (stringPeriod.isBlank()) throw IllegalStateException("Invalid period (is blank): $stringPeriod")
        val rawPeriod = stringPeriod.removePrefix("x-mbx-used-weight-")
        val m = rawPeriod.takeLast(1)
        val n = rawPeriod.dropLast(1).toLongOrNull()
            ?: throw IllegalStateException("Invalid period (not a number): $stringPeriod")
        return when (m) {
            "s" -> n * 1_000L
            "m" -> n * 60_000L
            "h" -> n * 3_600_000L
            "d" -> n * 86_400_000L
            else -> throw IllegalStateException("Invalid period (unknown unit): $stringPeriod")
        }
    }

    private fun updateLatestWeightUsed(response: ApiResponse<Any>) {
        val headers = response.headers ?: return

        period = headers.usedWeightHeaderName.removePrefix("X-MBX-USED-WEIGHT-")

        val timestamp = headers.date?.let { parseHttpDate(it) } ?: getCurrentTimestamp()

        if (timestamp > latestWeightUsedTimestamp.load()) {
            latestWeightUsed.set(headers.usedWeight)
            latestWeightUsedTimestamp.exchange(timestamp)
        }
    }

    private fun parseHttpDate(date: String): Long {
        return try {
            httpDateFormat.get().parse(date)?.time ?: getCurrentTimestamp()
        } catch (e: Exception) {
            logError(tag, e)
            getCurrentTimestamp()
        }
    }
}

private val httpDateFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
    SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("GMT")
    }
}