package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance

data class BinanceFutureAskBidTicker(
    val token: String,
    val lowestAsk: Double,
    val highestBid: Double,
)
