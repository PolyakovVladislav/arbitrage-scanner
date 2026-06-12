package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges

import kotlinx.serialization.Serializable

@Serializable
enum class ExchangeNameData {
    LBank, Mexc, Gate, Binance, Bingx, Aster, Okx
}