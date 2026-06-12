package dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models

import androidx.compose.runtime.Immutable

@Immutable
data class AlarmDialogUiState(
    val id: Int,
    val includedTokens: IncludedTokensUiState,
    val excludedTokens: ExcludedTokensUiState,
    val exchanges: ExchangesUiState,
    val fundingSpreadConditionState: MathConditionUiState,
    val selectedFundingAndSpreadCondition: String,
    val availableLogicalConditions: List<String>,
    val spreadConditionState: MathConditionUiState,
    val toast: String?,
    val closeDialog: Boolean
)
