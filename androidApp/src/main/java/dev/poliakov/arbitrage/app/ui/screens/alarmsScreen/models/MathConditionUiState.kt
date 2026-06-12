package dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class MathConditionUiState(
    val value: String,
    val mathCondition: String,
    val mathConditionEnabled: Boolean
)
