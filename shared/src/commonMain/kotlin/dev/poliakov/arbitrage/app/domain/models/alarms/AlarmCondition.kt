package dev.poliakov.arbitrage.app.domain.models.alarms

import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName

data class AlarmCondition(
    val id: Int,
    val isEnabled: Boolean,
    val tokens: TokenAlarmCondition,
    val exchanges: List<ExchangeName>,
    val fundingSpreadConditionValue: Double,
    val fundingSpreadMathCondition: MathCondition,
    val fundingSpreadConditionEnabled: Boolean,
    val fundingAndSpreadCondition: LogicalCondition,
    val spreadConditionValue: Double,
    val spreadMathCondition: MathCondition,
    val spreadConditionEnabled: Boolean
)