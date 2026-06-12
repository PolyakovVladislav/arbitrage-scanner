package dev.poliakov.arbitrage.app.domain.models.exchange

import kotlinx.serialization.Serializable

@Serializable
enum class ExchangeName {
    LBank, Mexc, Gate, Binance, Bingx, Aster, Okx
}