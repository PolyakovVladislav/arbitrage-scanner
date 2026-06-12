package dev.poliakov.arbitrage.app.data.api.models.bingx

import dev.poliakov.arbitrage.app.data.api.models.DoubleAsString
import kotlinx.serialization.Serializable

@Serializable
data class BingxTickerResponse(
    val code: Int,
    val msg: String,
    val data: List<BingxTickerData>
) {

    @Serializable
    data class BingxTickerData(
        val symbol: String,
        @Serializable(with = DoubleAsString::class)
        val quoteVolume: Double,
        @Serializable(with = DoubleAsString::class)
        val askPrice: Double,
        @Serializable(with = DoubleAsString::class)
        val bidPrice: Double
    )
}
