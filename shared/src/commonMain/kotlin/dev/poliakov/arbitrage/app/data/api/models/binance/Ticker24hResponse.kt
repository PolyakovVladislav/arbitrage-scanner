package dev.poliakov.arbitrage.app.data.api.models.binance

import dev.poliakov.arbitrage.app.data.api.models.DoubleAsString
import kotlinx.serialization.Serializable

@Serializable
data class Ticker24hResponse(
    val symbol: String,
    @Serializable(with = DoubleAsString::class)
    val quoteVolume: Double
)
