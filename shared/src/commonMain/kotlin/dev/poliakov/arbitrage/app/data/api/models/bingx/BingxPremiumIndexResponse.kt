package dev.poliakov.arbitrage.app.data.api.models.bingx

import dev.poliakov.arbitrage.app.data.api.models.FloatAsString
import kotlinx.serialization.Serializable

@Serializable
data class BingxPremiumIndexResponse(
    val code: Int,
    val msg: String,
    val data: List<BingxPremiumIndexData>
) {
    @Serializable
    data class BingxPremiumIndexData(
        val symbol: String,
        @Serializable(with = FloatAsString::class)
        val lastFundingRate: Float,
        val nextFundingTime: Long
    )
}
