package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable

@Serializable
data class MexcFundingRateResponse(
    val success: Boolean,
    val data: FundingRateData? = null,
    val message: String? = null
) {

    @Serializable
    data class FundingRateData(
        val fundingRate: Double,
        val collectCycle: Int,
        val nextSettleTime: Long,
        val timestamp: Long
    )
}