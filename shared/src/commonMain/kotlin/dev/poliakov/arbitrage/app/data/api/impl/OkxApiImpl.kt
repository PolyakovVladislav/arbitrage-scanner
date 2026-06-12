package dev.poliakov.arbitrage.app.data.api.impl

import dev.poliakov.arbitrage.app.data.api.OkxApi
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxApiResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxCandleResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxEnvelope
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxFundingRateHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxOrderBookResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxStatusEnvelope
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxWsMessage
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.Dispatchers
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

class OkxApiImpl(
    private val client: OkHttpClient
) : OkxApi {

    private val tag = "OkxApiImpl"
    private val BASE_URL = "https://eea.okx.com"
    private val WS_PUBLIC_URL = "wss://ws.okx.com:8443/ws/v5/public"
    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalSerializationApi::class)
    private inline fun <reified T> executeRequest(url: String): OkxApiResponse<List<T>> {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body
                    ?: return OkxApiResponse(response.code, null, null, response.message)

                if (!response.isSuccessful) {
                    val status = try {
                        json.decodeFromStream<OkxStatusEnvelope>(body.byteStream())
                    } catch (_: Exception) {
                        null
                    }
                    return OkxApiResponse(
                        httpCode = response.code,
                        okxCode = status?.code,
                        body = null,
                        message = status?.msg ?: response.message
                    )
                }

                try {
                    val envelope = json.decodeFromStream<OkxEnvelope<T>>(body.byteStream())
                    OkxApiResponse(
                        httpCode = response.code,
                        okxCode = envelope.code,
                        body = if (envelope.code == "0") envelope.data else null,
                        message = envelope.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    OkxApiResponse(response.code, null, null, e.message)
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            OkxApiResponse(-1, null, null, e.message)
        }
    }

    override fun getTickers(instType: String): OkxApiResponse<List<OkxTickerResponse>> {
        val url = "$BASE_URL/api/v5/market/tickers"
            .toHttpUrl().newBuilder()
            .addQueryParameter("instType", instType)
            .build().toString()

        return executeRequest(url)
    }

    override fun getFundingRate(instId: String): OkxApiResponse<List<OkxFundingRateResponse>> {
        val url = "$BASE_URL/api/v5/public/funding-rate"
            .toHttpUrl().newBuilder()
            .addQueryParameter("instId", instId)
            .build().toString()

        return executeRequest(url)
    }

    override fun getFundingRateHistory(
        instId: String,
        before: String?,
        after: String?,
        limit: Int?
    ): OkxApiResponse<List<OkxFundingRateHistoryResponse>> {
        val urlBuilder = "$BASE_URL/api/v5/public/funding-rate-history"
            .toHttpUrl().newBuilder()
            .addQueryParameter("instId", instId)
        before?.let { urlBuilder.addQueryParameter("before", it) }
        after?.let { urlBuilder.addQueryParameter("after", it) }
        limit?.let { urlBuilder.addQueryParameter("limit", it.toString()) }

        return executeRequest(urlBuilder.build().toString())
    }

    override fun getCandles(
        instId: String,
        bar: String?,
        after: String?,
        before: String?,
        limit: Int?
    ): OkxApiResponse<List<OkxCandleResponse>> {
        return executeRequest(
            candlesUrl(
                "$BASE_URL/api/v5/market/candles",
                instId,
                bar,
                after,
                before,
                limit
            )
        )
    }

    override fun getHistoryCandles(
        instId: String,
        bar: String?,
        after: String?,
        before: String?,
        limit: Int?
    ): OkxApiResponse<List<OkxCandleResponse>> {
        return executeRequest(
            candlesUrl("$BASE_URL/api/v5/market/history-candles", instId, bar, after, before, limit)
        )
    }

    private fun candlesUrl(
        base: String,
        instId: String,
        bar: String?,
        after: String?,
        before: String?,
        limit: Int?
    ): String {
        val urlBuilder = base
            .toHttpUrl().newBuilder()
            .addQueryParameter("instId", instId)
        bar?.let { urlBuilder.addQueryParameter("bar", it) }
        after?.let { urlBuilder.addQueryParameter("after", it) }
        before?.let { urlBuilder.addQueryParameter("before", it) }
        limit?.let { urlBuilder.addQueryParameter("limit", it.toString()) }
        return urlBuilder.build().toString()
    }

    override fun getOrderBook(instId: String, sz: Int?): OkxApiResponse<OkxOrderBookResponse> {
        val urlBuilder = "$BASE_URL/api/v5/market/books"
            .toHttpUrl().newBuilder()
            .addQueryParameter("instId", instId)
        sz?.let { urlBuilder.addQueryParameter("sz", it.toString()) }

        val response = executeRequest<OkxOrderBookResponse>(urlBuilder.build().toString())
        return OkxApiResponse(
            httpCode = response.httpCode,
            okxCode = response.okxCode,
            body = response.body?.firstOrNull(),
            message = response.message
        )
    }

    override fun getOrderBookFlow(
        instId: String,
        channel: String
    ): Flow<OkxOrderBookResponse> = callbackFlow {
        val wsRequest = Request.Builder().url(WS_PUBLIC_URL).build()

        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val subscribeMsg =
                    """{"op":"subscribe","args":[{"channel":"$channel","instId":"$instId"}]}"""
                webSocket.send(subscribeMsg)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text == "pong") return
                try {
                    val message = json.decodeFromString<OkxWsMessage>(text)
                    if (message.event != null) return
                    val book = message.data.firstOrNull() ?: return
                    trySend(book)
                } catch (e: Exception) {
                    logError(tag, "WS parse error: ${e.message}")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                logError(tag, "WebSocket failure: $t")
                close(t)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                logDebug(tag) { "WebSocket closing: $code / $reason" }
                webSocket.close(1000, null)
                close()
            }
        }

        val socket = client.newWebSocket(wsRequest, listener)

        launch {
            while (isActive) {
                delay(20_000)
                try {
                    socket.send("ping")
                } catch (_: Exception) {
                    break
                }
            }
        }

        awaitClose {
            logDebug(tag) { "WebSocket closed manually for $instId" }
            socket.cancel()
        }
    }.flowOn(Dispatchers.IO)
}
