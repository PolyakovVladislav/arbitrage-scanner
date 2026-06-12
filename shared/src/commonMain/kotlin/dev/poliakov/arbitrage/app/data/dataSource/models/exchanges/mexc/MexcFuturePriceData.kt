package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc

data class MexcFuturePriceData(
    val token: String,
    val lowestAsk: Double?,
    val highestBid: Double?,
    val amountTrade24: Double,
    val fundingFee: Float
)
