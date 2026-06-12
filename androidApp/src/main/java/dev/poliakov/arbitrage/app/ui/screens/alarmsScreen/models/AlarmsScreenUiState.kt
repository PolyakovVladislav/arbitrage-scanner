package dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class AlarmsScreenUiState(
    val backgroundDataFetching: Boolean,
    val marketDataFetchFrequency: String,
    val fundingDataFetchFrequency: String,
    val alarms: List<AlarmItemUiState>,
    val toast: String?
)
