package dev.poliakov.arbitrage.app.domain.models.exchange

data class RealtimeSpreadSnapshot(
    val status: Byte,
    val timestamp: Long,
    val error: Throwable? = null,
    val pair: RealtimeSpreadPair? = null,
)
