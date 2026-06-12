package dev.poliakov.arbitrage.app.domain.models.exchange

data class ExchangesSnapshot(
    val status: Byte,
    val timestamp: Long,
    val error: Throwable? = null,
    val exchanges: List<Exchange> = emptyList(),
)
