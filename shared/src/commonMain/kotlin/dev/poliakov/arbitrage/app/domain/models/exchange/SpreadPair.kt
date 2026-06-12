package dev.poliakov.arbitrage.app.domain.models.exchange

data class SpreadPair(
    val openSpread: List<Spread>,
    val closeSpread: List<Spread>,
)