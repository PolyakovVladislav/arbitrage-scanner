package dev.poliakov.arbitrage.app.domain.models.exchange.orderBook

import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus

data class OrderBookSnapshot(
    val status: Byte = LoadStatus.LOADING,
    val timestamp: Long = 0L,
    val error: Throwable? = null,
    val orderBook: OrderBook? = null,
)
