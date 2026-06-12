package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster

data class AsterFutureAskBidTicker(
    val token: String,
    val lowestAsk: Double,
    val highestBid: Double
)
