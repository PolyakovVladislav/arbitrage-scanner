package dev.poliakov.arbitrage.app.data.api.models.bingx

import dev.poliakov.arbitrage.app.data.api.models.FloatAsString
import kotlinx.serialization.Serializable

@Serializable
data class BingxFundingRateResponse(
    val code: Int,
    val msg: String,
    val data: List<BingxFundingRateData>?
) {
    @Serializable
    data class BingxFundingRateData(
        @Serializable(with = FloatAsString::class)
        val fundingRate: Float,
        val fundingTime: Long,
//        val markPrice: String
    )
}
