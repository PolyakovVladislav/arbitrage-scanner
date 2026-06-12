package dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models

import androidx.compose.runtime.Immutable

@Immutable
data class ExcludedTokensUiState(
    val isAnyChecked: Boolean,
    val searchQuery: String,
    val selectedTokens: List<String>,
    val availableTokens: List<String>
)