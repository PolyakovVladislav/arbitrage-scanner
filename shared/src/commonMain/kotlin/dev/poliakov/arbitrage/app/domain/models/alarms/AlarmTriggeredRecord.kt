package dev.poliakov.arbitrage.app.domain.models.alarms

import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType

data class AlarmTriggeredRecord(
    val id: Int,
    val alarmId: Int,
    val token: String,
    val exchangeOne: ExchangeName,
    val exchangeOnePositionType: PositionType,
    val exchangeTwo: ExchangeName,
    val exchangeTwoPositionType: PositionType,
    val timestamp: Long,
    val fundingSpread: Float?,
    val spread: Float
)