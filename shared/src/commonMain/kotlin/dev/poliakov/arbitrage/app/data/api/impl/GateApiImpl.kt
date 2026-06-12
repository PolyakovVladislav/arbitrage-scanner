package dev.poliakov.arbitrage.app.data.api.impl

import dev.poliakov.arbitrage.app.data.api.GateApi
import dev.poliakov.arbitrage.app.data.api.models.gate.OrderBookResponse
import dev.poliakov.arbitrage.log.logDebug
import io.gate.gateapi.ApiResponse
import io.gate.gateapi.Configuration
import io.gate.gateapi.api.FuturesApi
import io.gate.gateapi.models.Contract
import io.gate.gateapi.models.FundingRateRecord
import io.gate.gateapi.models.FuturesCandlestick
import io.gate.gateapi.models.FuturesTicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

class GateApiImpl(
    private val client: OkHttpClient
) : GateApi {

    private val tag = "GateApiImpl"

    private val futuresApi = FuturesApi(
        Configuration.getDefaultApiClient().apply {
            setBasePath("https://api.gateio.ws/api/v4")
        }
    )


    /**
     * List all futures contracts
     * Endpoint: GET /futures/{settle}/contracts
     * Request limit 200r / 10s
     * Settle is currency (e.g. usdt). Pass only lowercase settle
     * limit - max 100.
     * Don't pass limit and offset if you want to get all data
     */
    override fun getFuturesContractsData(
        settle: String,
        limit: Int?,
        offset: Int?
    ): List<Contract> {
        val res = futuresApi.listFuturesContracts(settle)
            .apply {
                if (limit != null && offset != null) {
                    limit(limit)
                    offset(offset)
                }
            }
            .execute()
        return res
    }

    /**
     * List futures tickers
     * Endpoint: GET /futures/{settle}/tickers
     * Request limit 200r / 10s
     * Settle is currency (e.g. usdt). Pass only lowercase settle
     */
    override fun getTickerData(settle: String): List<FuturesTicker> {
        val res = futuresApi.listFuturesTickers(settle).execute()
        return res
    }

    /**
     * Get futures K-line candlestick data.
     *
     * Request limit: max 200 requests per 10 seconds.
     *
     * @param settle Settlement currency (e.g., usdt). Pass in lowercase.
     * @param contract Futures contract pair (e.g., BTC_USDT). Pass in uppercase. To get mark or index price candlesticks, prefix with "mark_" or "index_".
     * @param interval Time interval between candlesticks (e.g., "1m", "1h", "1d", "1w"). Note: "1w" represents natural week (Mon-Sun), whereas "7d" is every 7 days from Unix epoch.
     * @param limit Maximum number of recent data points to return. Conflicts with start and end parameters. Max limit is 1000.
     * @param start Optional start timestamp (in seconds, Unix time). If provided, must be paired with 'end', and 'limit' cannot be used.
     * @param end Optional end timestamp (in seconds, Unix time). If provided, must be paired with 'start', and 'limit' cannot be used.
     *
     * @return List of futures candlestick data points.
     */
    override fun getKLineData(
        settle: String,
        contract: String,
        interval: String,
        limit: Int?,
        start: Long?,
        end: Long?,
    ): ApiResponse<List<FuturesCandlestick>> {

        val request = futuresApi.listFuturesCandlesticks(
            settle,
            contract,
        )
        request.interval(interval)
        request.limit(limit)
        if (start != null) {
            request.from(start)
        }
        if (end != null) {
            request.to(end)
        }
        return request.executeWithHttpInfo()
    }

    /**
     * Subscribes to the Gate.io WebSocket channel to receive real-time futures order book (depth) snapshots.
     *
     * @param settle    Settlement currency, e.g. "usdt". Pass as lowercase.
     * @param contract  Futures contract symbol, e.g. "BTC_USDT". Pass as uppercase.
     * @param level     Depth limit (number of price levels): allowed values are 1, 5, 10, 20, 50, 100.
     * @param interval  Update interval in milliseconds (e.g. 0 for on-change updates, or "100" for updates every 100 ms).
     *
     * @return [Flow]<[OrderBookResponse]> — a cold Flow emitting order book snapshots (asks, bids, contract, IDs, timestamps, etc.) as parsed data classes.
     */
    override fun getFuturesAskBidTicker(
        settle: String,
        contract: String,
        level: Int,
        interval: Int
    ): Flow<OrderBookResponse> {
        return callbackFlow {
            val wsRequest = Request.Builder()
                .url("wss://fx-ws.gateio.ws/v4/ws/$settle")
                .build()

            val listener = object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val subscribeMessage = """
                    {"channel" : "futures.order_book","event": "subscribe", "payload" : ["${contract.uppercase()}", "$level", "$interval"]}
            """.trimIndent()
                    webSocket.send(subscribeMessage)
                }

                private val json = Json { ignoreUnknownKeys = true }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (text.contains("ping")) {
                        webSocket.send("pong")
                    } else {
                        val res = json.decodeFromString<OrderBookResponse>(text)
                        trySend(res)
                    }
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    val decoded = try {
                        GZIPInputStream(ByteArrayInputStream(bytes.toByteArray()))
                            .bufferedReader(Charsets.UTF_8).readText()
                    } catch (e: Exception) {
                        bytes.utf8()
                    }

                    if (decoded.contains("ping")) {
                        webSocket.send("pong")
                    } else {
                        val res = Json.decodeFromString<OrderBookResponse>(decoded)
                        trySend(res)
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
        }
            .flowOn(Dispatchers.IO)
    }

    /**
     * Request limit 200r / 10s
     * Settle is currency (e.g. usdt). Pass only lowercase settle
     * Contract is pair (e.g. BTC_USDT). Pass only uppercase contract
     * limit - max 1000. Default limit is less than 1000.
     * Time is in seconds.
     * Returns last month only if from and to are not passed.
     */
    override fun getFuturesFundingRateHistoryData(
        settle: String,
        contract: String,
        limit: Int?,
        from: Long?,
        to: Long?
    ): List<FundingRateRecord> {
        return futuresApi.listFuturesFundingRateHistory(settle, contract)
            .apply {
                if (from != null && to != null) {
                    from(from)
                    to(to)
                }
                if (limit != null) {
                    limit(limit)
                }
            }
            .execute()
    }
}
