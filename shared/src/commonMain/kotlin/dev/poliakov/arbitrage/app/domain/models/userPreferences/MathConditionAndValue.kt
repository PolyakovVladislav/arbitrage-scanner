package dev.poliakov.arbitrage.app.domain.models.userPreferences

import dev.poliakov.arbitrage.app.domain.models.alarms.MathCondition

data class MathConditionAndValue(
    val isEnabled: Boolean,
    val mathCondition: MathCondition,
    val value: Double
)
