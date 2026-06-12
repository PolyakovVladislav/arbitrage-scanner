package dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class AlarmItemUiState(
    val id: Int,
    val isEnabled: Boolean,
    val tokens: String,
    val excludedTokens: String,
    val exchanges: String,
    val fundingSpreadConditionState: MathConditionUiState,
    val fundingAndSpreadCondition: String,
    val spreadConditionState: MathConditionUiState
)
