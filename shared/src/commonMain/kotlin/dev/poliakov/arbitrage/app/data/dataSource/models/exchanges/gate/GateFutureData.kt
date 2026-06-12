package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.gate

data class GateFutureData(
    val token: String,
    val lowestAsk: Double,
    val highestBid: Double,
    val amountTrade24: Double,
    val fundingFee: Float,
    val fundingClock: Long, //time left till funding fee applier
    val fundingTimeRate: Long //time rate for funding fee (e.g. 4 hors or 8 hours)
)