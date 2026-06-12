package dev.poliakov.arbitrage.app.data.api.impl

import dev.poliakov.arbitrage.app.data.api.MexcApi
import dev.poliakov.arbitrage.app.data.api.models.mexc.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcContractListResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcFundingHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcSupportedCurrenciesResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcTickersResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.OrderBookResponse
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException

class MexcApiImpl(
    private val client: OkHttpClient
) : MexcApi {

    private val tag = "MexcApiImpl"
    private val MEXC_CONTRACT_BASE_URL = "https://contract.mexc.com"
    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalSerializationApi::class)
    private inline fun <reified T> executeRequest(
        request: Request,
        requireSuccess: Boolean = false
    ): T {
        client.newCall(request).execute().use { response ->
            if (requireSuccess && !response.isSuccessful) throw IOException()
            val body = response.body ?: throw IOException()
            return json.decodeFromStream(body.byteStream())
        }
    }

    override fun getAvailableTokens(): MexcSupportedCurrenciesResponse {
        val request = Request.Builder()
            .url("$MEXC_CONTRACT_BASE_URL/api/v1/contract/support_currencies")
            .get()
            .build()

        return executeRequest(request, requireSuccess = true)
    }

    override fun getContractInformation(): MexcContractListResponse {
        val request = Request.Builder()
            .url("$MEXC_CONTRACT_BASE_URL/api/v1/contract/detail")
            .get()
            .build()

        return executeRequest(request)
    }

    override fun getFuturesOrderBookTicker(
        contract: String,
        limit: Int,
        pingToCheckWebSocketInterval: Long
    ): Flow<OrderBookResponse> =
        callbackFlow {
            val wsRequest = Request.Builder()
                .url("wss://contract.mexc.com/edge")
                .build()

            val listener = object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val subscribeMessage = """
                        {
                            "method":"sub.depth.full",
                            "param":{
                                "symbol":"$contract",
                                "limit":$limit
                            }
                        }
                    """.trimIndent()
                    webSocket.send(subscribeMessage)

                    launch {
                        while (isActive) {
                            delay(55_000)
                            try {
                                webSocket.send("{ \"method\": \"ping\" }")
                            } catch (e: Exception) {
                                logDebug(tag) { "Ping send failed: $e" }
                                cancel("Ping failed", e)
                            }
                        }
                    }
                }

                var pingToCheckWebSocketJob: Job? = null
                override fun onMessage(webSocket: WebSocket, text: String) {
                    pingToCheckWebSocketJob?.cancel()
                    pingToCheckWebSocketJob = launch {
                        delay(pingToCheckWebSocketInterval)
                        try {
                            webSocket.send("{ \"method\": \"ping\" }")
                        } catch (e: Exception) {
                            logDebug(tag) { "Web socket check hob job: ping send failed" }
                            cancel("Ping failed", e)
                        }
                    }
                    try {
                        val orderBook = json.decodeFromString<OrderBookResponse>(text)
                        trySend(orderBook)
                    } catch (e: Exception) {
                        logError(tag, e)
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    logDebug(tag) { "onFailure: throwable: $t, response: $response" }
                    close(t)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    logDebug(tag) { "onClosing: $code / $reason" }
                    webSocket.close(1000, null)
                    close()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    logDebug(tag) { "onClosed: $code / $reason" }
                    super.onClosed(webSocket, code, reason)
                }
            }

            val socket = client.newWebSocket(wsRequest, listener)

            awaitClose {
                socket.cancel()
            }
        }.flowOn(Dispatchers.IO)

    override fun getTickers(): MexcTickersResponse {
        val request = Request.Builder()
            .url("$MEXC_CONTRACT_BASE_URL/api/v1/contract/ticker")
            .get()
            .build()

        return executeRequest(request)
    }

    override fun getFundingRates(symbol: String): MexcFundingRateResponse {
        val request = Request.Builder()
            .url("$MEXC_CONTRACT_BASE_URL/api/v1/contract/funding_rate/${symbol.uppercase()}_USDT")
            .get()
            .build()

        return executeRequest(request)
    }

    override fun getKLines(
        symbol: String,
        interval: String,
        start: Long?,
        end: Long?
    ): KlineResponse {
        val url = "$MEXC_CONTRACT_BASE_URL/api/v1/contract/kline/$symbol"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("interval", interval)
            .apply {
                start?.let { addQueryParameter("start", it.toString()) }
                end?.let { addQueryParameter("end", it.toString()) }
            }
            .build()

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        return executeRequest(request)
    }

    override fun getFundingHistoryData(
        symbol: String,
        pageNum: Int,
        pageSize: Int
    ): MexcFundingHistoryResponse {
        val request = Request.Builder()
            .url(
                "$MEXC_CONTRACT_BASE_URL/api/v1/contract/funding_rate/history" +
                        "?symbol=$symbol&page_num=$pageNum&page_size=$pageSize"
            )
            .get()
            .build()

        return executeRequest(request)
    }
}
