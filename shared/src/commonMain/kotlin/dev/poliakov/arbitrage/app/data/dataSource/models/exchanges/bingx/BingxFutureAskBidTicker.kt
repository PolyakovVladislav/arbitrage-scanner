package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx

data class BingxFutureAskBidTicker(
    val token: String,
    val lowestAsk: Double,
    val highestBid: Double,
    val amountTrade24h: Double
)
