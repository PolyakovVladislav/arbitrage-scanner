package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster

data class AsterFutureLimitData(
    val token: String,
    val limitLong: Double?,
    val limitShort: Double?
)
