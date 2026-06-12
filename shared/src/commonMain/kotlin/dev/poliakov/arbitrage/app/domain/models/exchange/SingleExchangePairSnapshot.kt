package dev.poliakov.arbitrage.app.domain.models.exchange

data class SingleExchangePairSnapshot(
    val status: Byte,
    val error: Throwable? = null,
    val pair: ExchangePair? = null,
)
