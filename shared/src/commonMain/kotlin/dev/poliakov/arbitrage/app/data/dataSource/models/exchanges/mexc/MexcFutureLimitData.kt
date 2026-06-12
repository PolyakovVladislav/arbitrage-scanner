package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc

data class MexcFutureLimitData(
    val token: String,
    val limitShort: Double,
    val limitLong: Double
)
