package dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models

import androidx.compose.runtime.Immutable

@Immutable
data class MathConditionUiState(
    val value: String,
    val currentMathCondition: String,
    val availableMathConditions: List<String>,
    val mathConditionEnabled: Boolean
)
