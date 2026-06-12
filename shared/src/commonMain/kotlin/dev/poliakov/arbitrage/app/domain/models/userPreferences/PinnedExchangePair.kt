package dev.poliakov.arbitrage.app.domain.models.userPreferences

import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType

data class PinnedExchangePair(
    val id: Int,
    val token: String,
    val exchangeName1: ExchangeName,
    val positionTypeExchange1: PositionType,
    val exchangeName2: ExchangeName,
    val positionTypeExchange2: PositionType
)