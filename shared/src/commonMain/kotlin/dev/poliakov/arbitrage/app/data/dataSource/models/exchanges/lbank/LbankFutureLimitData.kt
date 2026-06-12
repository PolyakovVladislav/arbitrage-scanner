package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank

data class LbankFutureLimitData(
    val token: String,
    val limitLong: Double,
    val limitShort: Double,
)
