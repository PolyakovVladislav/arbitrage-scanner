package dev.poliakov.arbitrage.app.domain.models.exchange

data class ExchangePairsSnapshot(
    val status: Byte,
    val timestamp: Long,
    val error: Throwable? = null,
    val pairs: List<ExchangePair> = emptyList(),
)
