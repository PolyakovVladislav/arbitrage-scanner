package dev.poliakov.arbitrage.app.domain.models.exchange

data class KLine(
    val openPrice: Double,
    val beginTime: Long
)