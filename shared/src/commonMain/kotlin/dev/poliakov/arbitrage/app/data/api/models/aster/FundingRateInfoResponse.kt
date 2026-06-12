package dev.poliakov.arbitrage.app.data.api.models.aster

import kotlinx.serialization.Serializable

@Serializable
data class FundingRateInfoResponse(
    val symbol: String,
    val fundingIntervalHours: Int
)

