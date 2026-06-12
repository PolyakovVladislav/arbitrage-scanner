package dev.poliakov.arbitrage.app.data.api.impl

import dev.poliakov.arbitrage.app.data.api.BinanceApi
import dev.poliakov.arbitrage.app.data.api.models.binance.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.DepthUpdateResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.ExchangeInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.FundingHistoryRateResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.FundingRateInfoResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.MarkPriceResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.OrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.SymbolOrderBookTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.Ticker24hResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.rateLimitHeadersOrNull
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class BinanceApiImpl(
    private val client: OkHttpClient
) : BinanceApi {

    private val tag = "BinanceApiImpl"
    private val BINANCE_FUTURES_BASE_URL = "https://fapi.binance.com"
    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalSerializationApi::class)
    private fun <T> executeRequest(
        url: HttpUrl,
        deserializer: DeserializationStrategy<T>
    ): ApiResponse<T> {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { response ->
                val headers = response.headers.rateLimitHeadersOrNull()
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(response.code, null, response.message, headers)
                }

                try {
                    ApiResponse(
                        code = response.code,
                        body = json.decodeFromStream(deserializer, body.byteStream()),
                        message = response.message,
                        headers = headers
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(response.code, null, e.message, headers)
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(-1, null, e.message, null)
        }
    }

    private inline fun <A, B> ApiResponse<A>.mapBody(transform: (A) -> B): ApiResponse<B> =
        ApiResponse(code, body?.let(transform), message, headers)

    private fun endpoint(path: String, symbol: String? = null): HttpUrl {
        val builder = "$BINANCE_FUTURES_BASE_URL$path".toHttpUrl().newBuilder()
        symbol?.let { builder.addQueryParameter("symbol", it) }
        return builder.build()
    }

    private fun <T> executeSymbolAwareRequest(
        url: HttpUrl,
        symbol: String?,
        deserializer: KSerializer<T>
    ): ApiResponse<List<T>> = if (symbol != null) {
        executeRequest(url, deserializer).mapBody { listOf(it) }
    } else {
        executeRequest(url, ListSerializer(deserializer))
    }

    override fun getExchangeInformation(): ApiResponse<ExchangeInformationResponse> =
        executeRequest(
            endpoint("/fapi/v1/exchangeInfo"),
            ExchangeInformationResponse.serializer()
        )

    override fun getMarkPrices(symbol: String?): ApiResponse<List<MarkPriceResponse>> =
        executeSymbolAwareRequest(
            endpoint("/fapi/v1/premiumIndex", symbol),
            symbol,
            MarkPriceResponse.serializer()
        )

    override fun getSymbolOrderBookTickers(symbol: String?): ApiResponse<List<SymbolOrderBookTickerResponse>> =
        executeSymbolAwareRequest(
            endpoint("/fapi/v1/ticker/bookTicker", symbol),
            symbol,
            SymbolOrderBookTickerResponse.serializer()
        )

    override fun get24hTicker(symbol: String?): ApiResponse<List<Ticker24hResponse>> =
        executeSymbolAwareRequest(
            endpoint("/fapi/v1/ticker/24hr", symbol),
            symbol,
            Ticker24hResponse.serializer()
        )

    override fun getFundingInfo(): ApiResponse<List<FundingRateInfoResponse>> =
        executeRequest(
            endpoint("/fapi/v1/fundingInfo"),
            ListSerializer(FundingRateInfoResponse.serializer())
        )

    override fun getFundingHistoryRate(
        symbol: String,
        startTime: Long?,
        endTime: Long?,
        limit: Int?
    ): ApiResponse<List<FundingHistoryRateResponse>> {
        val urlBuilder = "$BINANCE_FUTURES_BASE_URL/fapi/v1/fundingRate"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("symbol", symbol)

        startTime?.let { urlBuilder.addQueryParameter("startTime", it.toString()) }
        endTime?.let { urlBuilder.addQueryParameter("endTime", it.toString()) }
        limit?.let { urlBuilder.addQueryParameter("limit", it.toString()) }

        return executeRequest(
            urlBuilder.build(),
            ListSerializer(FundingHistoryRateResponse.serializer())
        )
    }

    override fun getKlines(
        symbol: String,
        interval: String,
        startTime: Long?,
        endTime: Long?,
        limit: Int?
    ): ApiResponse<List<KlineResponse>> {
        val urlBuilder = "$BINANCE_FUTURES_BASE_URL/fapi/v1/klines"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("symbol", symbol)
            .addQueryParameter("interval", interval)

        startTime?.let { urlBuilder.addQueryParameter("startTime", it.toString()) }
        endTime?.let { urlBuilder.addQueryParameter("endTime", it.toString()) }
        limit?.let { urlBuilder.addQueryParameter("limit", it.toString()) }

        return executeRequest(urlBuilder.build(), KlineResponse.KlineResponseListSerializer)
    }

    override fun getOrderBookDepth(
        symbol: String,
        limit: Int?
    ): ApiResponse<OrderBookResponse> {
        val urlBuilder = "$BINANCE_FUTURES_BASE_URL/fapi/v1/depth"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("symbol", symbol)

        limit?.let { urlBuilder.addQueryParameter("limit", it.toString()) }

        return executeRequest(urlBuilder.build(), OrderBookResponse.serializer())
    }

    override fun getFuturesOrderBookFlow(
        symbol: String,
        level: Int,
        updateRateMs: Int
    ): Flow<DepthUpdateResponse> = callbackFlow {
        val url = "wss://fstream.binance.com/ws/$symbol@depth$level@${updateRateMs}ms"

        val wsRequest = Request.Builder()
            .url(url)
            .build()

        val listener = object : WebSocketListener() {

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val parsed = json.decodeFromString<DepthUpdateResponse>(text)
                    trySend(parsed)
                } catch (e: Exception) {
                    logError(tag, "Parse error: ${e.message}")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                logError(tag, "WebSocket failure: throwable=$t, response=$response")
                close(t)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                logDebug(tag) { "WebSocket closing: $code / $reason" }
                webSocket.close(1000, null)
                close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                logDebug(tag) { "WebSocket closed: $code / $reason" }
                super.onClosed(webSocket, code, reason)
            }
        }

        val socket = client.newWebSocket(wsRequest, listener)

        awaitClose {
            logDebug(tag) { "WebSocket closed manually for $symbol" }
            socket.cancel()
        }
    }.flowOn(Dispatchers.IO)
}
