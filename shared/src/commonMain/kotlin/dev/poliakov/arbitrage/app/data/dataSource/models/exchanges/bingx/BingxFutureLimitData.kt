package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx

data class BingxFutureLimitData(
    val token: String,
    val limitLong: Double,
    val limitShort: Double,
)
