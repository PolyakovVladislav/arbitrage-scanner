package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable

@Serializable
data class OrderBookResponse(
    val data: OrderBook? = null,
    val channel: String,
    val ts: Long
) {

    @Serializable
    data class OrderBook(
        val asks: List<List<Double>>,
        val bids: List<List<Double>>
    )
}