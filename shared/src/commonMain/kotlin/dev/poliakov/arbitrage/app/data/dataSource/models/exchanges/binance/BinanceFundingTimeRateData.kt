package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance

data class BinanceFundingTimeRateData(
    val token: String,
    val fundingTimeRate: Long
)
