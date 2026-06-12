package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance

data class BinanceFundingData(
    val token: String,
    val fundingFee: Float,
    val fundingClock: Long, //time left till funding fee applier
)
