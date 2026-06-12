package dev.poliakov.arbitrage.app.data.api.impl

import dev.poliakov.arbitrage.app.data.api.AsterApi
import dev.poliakov.arbitrage.app.data.api.models.aster.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.DepthUpdateResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.ExchangeInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.FundingHistoryRateResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.FundingRateInfoResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.MarkPriceResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.OrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.SymbolOrderBookTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.Ticker24hResponse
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

class AsterApiImpl(
    private val client: OkHttpClient
) : AsterApi {

    private val tag = "AsterApiImpl"
    private val ASTER_FUTURES_BASE_URL = "https://fapi.asterdex.com"
    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalSerializationApi::class)
    private fun <T> executeRequest(
        url: HttpUrl,
        deserializer: DeserializationStrategy<T>
    ): ApiResponse<T> {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(response.code, null, response.message)
                }

                try {
                    ApiResponse(
                        code = response.code,
                        body = json.decodeFromStream(deserializer, body.byteStream()),
                        message = response.message
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(response.code, null, e.message)
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(-1, null, e.message)
        }
    }

    private inline fun <A, B> ApiResponse<A>.mapBody(transform: (A) -> B): ApiResponse<B> =
        ApiResponse(code, body?.let(transform), message)

    private fun endpoint(path: String, symbol: String? = null): HttpUrl {
        val builder = "$ASTER_FUTURES_BASE_URL$path".toHttpUrl().newBuilder()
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
            endpoint("/fapi/v3/exchangeInfo"),
            ExchangeInformationResponse.serializer()
        )

    override fun getMarkPrices(symbol: String?): ApiResponse<List<MarkPriceResponse>> =
        executeSymbolAwareRequest(
            endpoint("/fapi/v3/premiumIndex", symbol),
            symbol,
            MarkPriceResponse.serializer()
        )

    override fun getSymbolOrderBookTickers(symbol: String?): ApiResponse<List<SymbolOrderBookTickerResponse>> =
        executeSymbolAwareRequest(
            endpoint("/fapi/v3/ticker/bookTicker", symbol),
            symbol,
            SymbolOrderBookTickerResponse.serializer()
        )

    override fun get24hTicker(symbol: String?): ApiResponse<List<Ticker24hResponse>> =
        executeSymbolAwareRequest(
            endpoint("/fapi/v3/ticker/24hr", symbol),
            symbol,
            Ticker24hResponse.serializer()
        )

    override fun getFundingInfo(symbol: String?): ApiResponse<List<FundingRateInfoResponse>> =
        executeRequest(
            endpoint("/fapi/v3/fundingInfo", symbol),
            ListSerializer(FundingRateInfoResponse.serializer())
        )

    override fun getFundingHistoryRate(
        symbol: String,
        startTime: Long?,
        endTime: Long?,
        limit: Int?
    ): ApiResponse<List<FundingHistoryRateResponse>> {
        val urlBuilder = "$ASTER_FUTURES_BASE_URL/fapi/v3/fundingRate"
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
        val urlBuilder = "$ASTER_FUTURES_BASE_URL/fapi/v3/klines"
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
        val urlBuilder = "$ASTER_FUTURES_BASE_URL/fapi/v3/depth"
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
        val streamSymbol = symbol.lowercase()
        val url = "wss://fstream.asterdex.com/ws/$streamSymbol@depth$level@${updateRateMs}ms"

        val wsRequest = Request.Builder().url(url).build()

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
