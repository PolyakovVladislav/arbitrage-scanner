package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx

data class OkxFutureAskBidTicker(
    val token: String,
    val lowestAsk: Double,
    val highestBid: Double,
    val amount24h: Double
)
