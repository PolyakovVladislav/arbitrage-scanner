package dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models

import androidx.compose.runtime.Immutable

@Immutable
data class ExchangesUiState(
    val selectedExchanges: List<String>,
    val availableExchanges: List<String>,
)