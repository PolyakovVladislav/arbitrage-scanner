package dev.poliakov.arbitrage.app.data.api.models.aster

import dev.poliakov.arbitrage.app.data.api.models.FloatAsString
import kotlinx.serialization.Serializable

@Serializable
data class MarkPriceResponse(
    val symbol: String,
    @Serializable(with = FloatAsString::class)
    val lastFundingRate: Float,
    val nextFundingTime: Long
)
