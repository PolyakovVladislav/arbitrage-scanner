package dev.poliakov.arbitrage.app.data.api.models.binance

import dev.poliakov.arbitrage.app.data.api.models.DoubleAsString
import kotlinx.serialization.Serializable

@Serializable
data class SymbolOrderBookTickerResponse(
    val symbol: String,
    @Serializable(with = DoubleAsString::class)
    val bidPrice: Double,
    @Serializable(with = DoubleAsString::class)
    val askPrice: Double
)
