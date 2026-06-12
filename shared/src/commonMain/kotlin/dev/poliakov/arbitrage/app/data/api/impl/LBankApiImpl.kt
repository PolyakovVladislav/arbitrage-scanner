package dev.poliakov.arbitrage.app.data.api.impl

import dev.poliakov.arbitrage.app.data.api.LBankApi
import dev.poliakov.arbitrage.app.data.api.models.lbank.ContractInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.FundingHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.InstrumentResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.LBankFuturesMarketDataResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.LBankOrderBookResponse
import dev.poliakov.arbitrage.log.logDebug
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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayInputStream
import java.io.IOException
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.zip.GZIPInputStream

@OptIn(ExperimentalSerializationApi::class)
class LBankApiImpl(
    private val client: OkHttpClient,
    private val fundingHistoryClient: OkHttpClient
) : LBankApi {

    private val tag = "LBankApiImpl"
    private val LBANK_CONTRACT_BASE_URL: String = "https://lbkperp.lbank.com"
    private val json = Json { ignoreUnknownKeys = true }

    override fun getFuturesMarketData(): LBankFuturesMarketDataResponse {
        val request: Request = Request.Builder()
            .url("$LBANK_CONTRACT_BASE_URL/cfd/openApi/v1/pub/marketData?productGroup=SwapU")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body ?: throw IOException()
            return json.decodeFromStream(body.byteStream())
        }
    }

    override fun getFuturesContractInformation(): ContractInformationResponse {
        val request = Request.Builder()
            .url("$LBANK_CONTRACT_BASE_URL/cfd/openApi/v1/pub/instrument?productGroup=SwapU")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body ?: throw IOException()
            return json.decodeFromStream(body.byteStream())
        }
    }

    override fun getFutureAskBidTicker(
        symbol: String,
        priceTick: Double,
        pingToCheckWebSocketInterval: Long
    ): Flow<LBankOrderBookResponse> {
        return callbackFlow {
            val wsRequest = Request.Builder()
                .url("wss://uuws.ierpifvid.com/ws/v3")
                .build()

            var pingToCheckWebSocketJob: Job? = null

            val listener = object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val tick = DecimalFormat(
                        "#0.################",
                        DecimalFormatSymbols(Locale.US)
                    ).format(priceTick)

                    val subscribeMessage = """
                        {
                          "x": 3,
                          "y": "3000000001",
                          "a": {
                            "i": "${symbol.uppercase()}USDT_${tick}_25"
                          },
                          "z": 1
                        }
                    """.trimIndent()
                    webSocket.send(subscribeMessage)

                    launch {
                        while (isActive) {
                            delay(6_000)
                            try {
                                webSocket.send("Ping")
                            } catch (e: Exception) {
                                logDebug(tag) { "Ping send failed: $e" }
                                cancel("Ping failed", e)
                            }
                        }
                    }
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    pingToCheckWebSocketJob?.cancel()
                    pingToCheckWebSocketJob = launch {
                        delay(pingToCheckWebSocketInterval)
                        try {
                            webSocket.send("Ping")
                        } catch (e: Exception) {
                            logDebug(tag) { "Web socket check hob job: ping send failed" }
                            cancel("Ping failed", e)
                        }
                    }
                    val decoded = try {
                        GZIPInputStream(ByteArrayInputStream(bytes.toByteArray()))
                            .bufferedReader(Charsets.UTF_8).readText()
                    } catch (_: Exception) {
                        bytes.utf8()
                    }
                    val res = json.decodeFromString<LBankOrderBookResponse>(decoded)
                    trySend(res)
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
    }

    override fun getFundingHistoryData(
        symbol: String,
        productGroup: String,
        startTime: Long,
        endTime: Long,
        pageSize: Int,
        pageNo: Int
    ): FundingHistoryResponse {
        val base = "https://lbkperp.lbank.com/cfd/instrment/v1/fundRateList"

        val url = base.toHttpUrlOrNull()!!.newBuilder().apply {
            addQueryParameter("ProductGroup", productGroup)
            addQueryParameter("instrumentID", symbol)
            addQueryParameter("startTime", startTime.toString())
            addQueryParameter("endTime", endTime.toString())
            addQueryParameter("pageSize", "200")
            addQueryParameter("pageNo", pageNo.toString())
        }.build()

        val request = Request.Builder()
            .url(url)
            .header("source", "4")
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body ?: throw IOException()
            return json.decodeFromStream(body.byteStream())
        }
    }

    override fun getKLines(
        instrumentID: String,
        startDatetime: Long?,
        exchangeID: String,
        count: Int?,
        type: String
    ): KlineResponse {
        val base = "https://lbkperp.lbank.com/cfd/query/v1.0/KLine"

        val url = base.toHttpUrlOrNull()!!.newBuilder().apply {
            addQueryParameter("instrumentID", instrumentID)
            startDatetime?.let { addQueryParameter("startDatetime", startDatetime.toString()) }
            addQueryParameter("exchangeID", exchangeID)
            count?.let { addQueryParameter("count", count.toString()) }
            addQueryParameter("type", type)
        }.build()

        val request = Request.Builder()
            .url(url)
            .header("source", "4")
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body ?: throw IOException()
            return json.decodeFromStream(body.byteStream())
        }
    }

    override fun getInstrument(instrumentID: String): InstrumentResponse {
        val bodyJson = buildJsonObject {
            put("productGroup", "SwapU")
            put("instrumentID", instrumentID)
            put("asset", "USDT")
        }.toString()

        val request = Request.Builder()
            .url("https://uuapi.rerrkvifj.com/cfd/agg/v1/sendQryAll")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("source", "4")
            .build()

        client.newCall(request).execute().use { response ->
            val respBody = response.body ?: throw IOException()
            return json.decodeFromStream(respBody.byteStream())
        }
    }
}
