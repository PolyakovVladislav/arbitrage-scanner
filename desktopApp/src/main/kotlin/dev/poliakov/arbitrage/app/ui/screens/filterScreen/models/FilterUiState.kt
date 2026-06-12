package dev.poliakov.arbitrage.app.ui.screens.filterScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class FilterUiState(
    val exchangeUiStateList: List<ExchangeUiState>,
    val logicalCondition: List<LogicalConditionUiState>,
    val fundingSpreadCondition: MathConditionUiState,
    val spreadCondition: MathConditionUiState,
    val amountTrade24hConditions: MathConditionUiState,
    val limitsCondition: MathConditionUiState,
    val fundingSum24h: MathConditionUiState,
    val fundingSum2Days: MathConditionUiState,
    val fundingSum3Days: MathConditionUiState,
    val fundingSum7Days: MathConditionUiState,
    val fundingSum14Days: MathConditionUiState
)
