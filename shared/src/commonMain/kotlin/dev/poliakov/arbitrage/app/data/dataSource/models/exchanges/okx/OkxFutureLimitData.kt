package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx

data class OkxFutureLimitData(
    val token: String,
    val limitLong: Double?,
    val limitShort: Double?
)
