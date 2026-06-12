package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logDebug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

class TestUseCase() {

    @Serializable
    data class MarginTierResponse(
        val success: Boolean,
        val code: Int? = null,
        val message: String? = null,
        val data: List<MarginTier>? = null
    )

    @Serializable
    data class MarginTier(
        val tier: Int,
        val minSize: String,
        val maxSize: String,
        val maintenanceMarginRate: String,
        val initialMarginRate: String,
        val maxLeverage: Int
    )

    suspend fun invoke() = withContext(Dispatchers.IO) {
        val tag = "Test"
        val client = OkHttpClient.Builder().build()


        val request = Request.Builder()
            .url("https://open-api.bingx.com/openApi/v1/quote/contract/marginTiered/get?symbol=NCCOGOLD2USD-USDT")
            .addHeader("timestamp", getCurrentTimestamp().toString())
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val jsonString = response.body.string()
            val json = Json { ignoreUnknownKeys = true }

            logDebug(tag) { jsonString }
            val result: MarginTierResponse? = json.decodeFromString(jsonString)
            logDebug(tag) { result.toString() }

        }
    }
}