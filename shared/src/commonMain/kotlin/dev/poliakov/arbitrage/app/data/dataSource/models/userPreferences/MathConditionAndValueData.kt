package dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences

import kotlinx.serialization.Serializable

@Serializable
data class MathConditionAndValueData(
    val isEnabled: Boolean,
    val mathCondition: MathConditionData,
    val value: Double
)