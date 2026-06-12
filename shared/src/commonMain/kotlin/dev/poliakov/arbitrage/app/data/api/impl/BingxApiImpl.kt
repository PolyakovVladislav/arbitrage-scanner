package dev.poliakov.arbitrage.app.data.api.impl

import dev.poliakov.arbitrage.app.data.api.BingxApi
import dev.poliakov.arbitrage.app.data.api.models.bingx.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxContractResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxDepthUpdateResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxKlinesResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxLeverageResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxPremiumIndexResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxTradingRulesResponse
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@OptIn(ExperimentalSerializationApi::class)
class BingxApiImpl(
    private val client: OkHttpClient
) : BingxApi {

    private val tag = "BingxApiImpl"
    private val BASE_URL = "https://open-api.bingx.com"
    private val json = Json { ignoreUnknownKeys = true }

    override fun getContracts(): ApiResponse<List<BingxContractResponse.BingxContractData>> {
        val request = Request.Builder()
            .url("$BASE_URL/openApi/swap/v2/quote/contracts")
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(
                        code = response.code,
                        body = null,
                        message = response.message
                    )
                }

                return try {
                    val parsed = json.decodeFromStream<BingxContractResponse>(body.byteStream())
                    ApiResponse(
                        code = parsed.code,
                        body = parsed.data,
                        message = parsed.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(
                        code = response.code,
                        body = null,
                        message = "JSON parse error: ${e.message}"
                    )
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(
                code = -1,
                body = null,
                message = e.message ?: "Network error"
            )
        }
    }

    override fun getTickers(): ApiResponse<List<BingxTickerResponse.BingxTickerData>> {
        val request = Request.Builder()
            .url("$BASE_URL/openApi/swap/v2/quote/ticker")
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(
                        code = response.code,
                        body = null,
                        message = response.message
                    )
                }

                return try {
                    val parsed = json.decodeFromStream<BingxTickerResponse>(body.byteStream())
                    ApiResponse(
                        code = parsed.code,
                        body = parsed.data,
                        message = parsed.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(
                        code = response.code,
                        body = null,
                        message = "JSON parse error: ${e.message}"
                    )
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(
                code = -1,
                body = null,
                message = e.message ?: "Network error"
            )
        }
    }

    override fun getPremiumIndex(): ApiResponse<List<BingxPremiumIndexResponse.BingxPremiumIndexData>> {
        val request = Request.Builder()
            .url("$BASE_URL/openApi/swap/v2/quote/premiumIndex")
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(
                        code = response.code,
                        body = null,
                        message = response.message
                    )
                }

                return try {
                    val parsed = json.decodeFromStream<BingxPremiumIndexResponse>(body.byteStream())
                    ApiResponse(
                        code = parsed.code,
                        body = parsed.data,
                        message = parsed.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(
                        code = response.code,
                        body = null,
                        message = "JSON parse error: ${e.message}"
                    )
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(
                code = -1,
                body = null,
                message = e.message ?: "Network error"
            )
        }
    }

    override fun getTradingRules(
        symbol: String,
        timestamp: Long
    ): ApiResponse<BingxTradingRulesResponse.BingxTradingRulesData> {
        val request = Request.Builder()
            .url("$BASE_URL/openApi/swap/v1/tradingRules?symbol=$symbol&timestamp=$timestamp")
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(
                        code = response.code,
                        body = null,
                        message = response.message
                    )
                }

                return try {
                    val parsed = json.decodeFromStream<BingxTradingRulesResponse>(body.byteStream())
                    ApiResponse(
                        code = parsed.code,
                        body = parsed.data,
                        message = parsed.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(
                        code = response.code,
                        body = null,
                        message = "JSON parse error: ${e.message}"
                    )
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(
                code = -1,
                body = null,
                message = e.message ?: "Network error"
            )
        }
    }

    override fun getFundingRates(
        symbol: String,
        startTime: Long?,
        endTime: Long?,
        limit: Int?
    ): ApiResponse<List<BingxFundingRateResponse.BingxFundingRateData>> {
        val urlBuilder = "$BASE_URL/openApi/swap/v2/quote/fundingRate"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("symbol", symbol)

        startTime?.let { urlBuilder.addQueryParameter("startTime", it.toString()) }
        endTime?.let { urlBuilder.addQueryParameter("endTime", it.toString()) }
        limit?.let { urlBuilder.addQueryParameter("limit", it.toString()) }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(
                        code = response.code,
                        body = null,
                        message = response.message
                    )
                }

                return try {
                    val parsed = json.decodeFromStream<BingxFundingRateResponse>(body.byteStream())
                    ApiResponse(
                        code = parsed.code,
                        body = parsed.data,
                        message = parsed.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(
                        code = response.code,
                        body = null,
                        message = "JSON parse error: ${e.message}"
                    )
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(
                code = -1,
                body = null,
                message = e.message ?: "Network error"
            )
        }
    }


    override fun getKlines(
        symbol: String,
        interval: String,
        startTime: Long?,
        endTime: Long?,
        limit: Int?
    ): ApiResponse<List<BingxKlinesResponse.BingxKlineData>> {
        val urlBuilder = "$BASE_URL/openApi/swap/v3/quote/klines"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("symbol", symbol)
            .addQueryParameter("interval", interval)

        startTime?.let { urlBuilder.addQueryParameter("startTime", it.toString()) }
        endTime?.let { urlBuilder.addQueryParameter("endTime", it.toString()) }
        limit?.let { urlBuilder.addQueryParameter("limit", it.toString()) }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(
                        code = response.code,
                        body = null,
                        message = response.message
                    )
                }

                return try {
                    val parsed = json.decodeFromStream<BingxKlinesResponse>(body.byteStream())
                    ApiResponse(
                        code = parsed.code,
                        body = parsed.data,
                        message = parsed.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(
                        code = response.code,
                        body = null,
                        message = "JSON parse error: ${e.message}"
                    )
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(
                code = -1,
                body = null,
                message = e.message ?: "Network error"
            )
        }
    }

    override fun getFuturesOrderBookFlow(
        symbol: String,
        limit: Int,
        interval: Int
    ): Flow<BingxDepthUpdateResponse> = callbackFlow {
        val url = "wss://open-api-swap.bingx.com/swap-market"

        val subscribeMessage = """
        {
            "id": "${symbol.hashCode()}",
            "reqType": "sub",
            "dataType": "${symbol}@depth${limit}@${interval}ms"
        }
    """.trimIndent()

        val wsRequest = Request.Builder()
            .url(url)
            .build()

        val listener = object : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                logDebug(tag) { "WebSocket opened for $symbol depth$limit ($interval)ms" }
                webSocket.send(subscribeMessage)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val decoded = try {
                    GZIPInputStream(ByteArrayInputStream(bytes.toByteArray()))
                        .bufferedReader(Charsets.UTF_8)
                        .readText()
                } catch (_: Exception) {
                    bytes.utf8()
                }

                if (decoded.equals("Ping", ignoreCase = true)) {
                    try {
                        webSocket.send("Pong")
                    } catch (e: Exception) {
                        logError(tag, e)
                        cancel("Ping failed", e)
                    }
                } else {
                    try {
                        val parsed = json.decodeFromString<BingxDepthUpdateResponse>(decoded)
                        trySend(parsed)
                    } catch (e: Exception) {
                        logError(tag, e)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                logError(tag, "WebSocket failure: $t, response=$response")
                close(t)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                logDebug(tag) { "WebSocket closing: $code / $reason" }
                webSocket.close(1000, null)
                close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                logDebug(tag) { "WebSocket closed: $code / $reason" }
            }
        }

        val socket = client.newWebSocket(wsRequest, listener)

        awaitClose {
            logDebug(tag) { "WebSocket manually closed for $symbol" }
            val unsubscribeMessage = """
            {
                "id": "${symbol.hashCode()}",
                "reqType": "unsub",
                "dataType": "${symbol}@depth${limit}@${interval}ms"
            }
        """.trimIndent()
            socket.send(unsubscribeMessage)
            socket.cancel()
        }
    }.flowOn(Dispatchers.IO)

    override fun getLeverageAndLimits(
        symbol: String,
        apiPublicKey: String,
        apiSecretKey: String,
        timestamp: Long,
        recvWindow: Long?
    ): ApiResponse<BingxLeverageResponse.LeverageData> {
        val params = buildString {
            append("symbol=").append(symbol)
            append("&timestamp=").append(timestamp)
            if (recvWindow != null) {
                append("&recvWindow=").append(recvWindow)
            }
        }

        val signature = hmacSha256Hex(
            params,
            apiSecretKey
        )

        val url = "$BASE_URL/openApi/swap/v2/trade/leverage?$params&signature=$signature"

        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader(
                "X-BX-APIKEY",
                apiPublicKey
            )
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body

                if (body == null || !response.isSuccessful) {
                    return ApiResponse(
                        code = response.code,
                        body = null,
                        message = response.message
                    )
                }

                return try {
                    val parsed = json.decodeFromStream<BingxLeverageResponse>(body.byteStream())
                    ApiResponse(
                        code = parsed.code,
                        body = parsed.data,
                        message = parsed.msg
                    )
                } catch (e: Exception) {
                    logError(tag, e)
                    ApiResponse(
                        code = response.code,
                        body = null,
                        message = "JSON parse error: ${e.message}"
                    )
                }
            }
        } catch (e: Exception) {
            logError(tag, e)
            ApiResponse(
                code = -1,
                body = null,
                message = e.message ?: "Network error"
            )
        }
    }

    private fun hmacSha256Hex(data: String, key: String): String {
        val algorithm = "HmacSHA256"
        val mac = Mac.getInstance(algorithm)
        val secretKeySpec = SecretKeySpec(key.toByteArray(Charsets.UTF_8), algorithm)
        mac.init(secretKeySpec)
        val hash = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
    }
}
