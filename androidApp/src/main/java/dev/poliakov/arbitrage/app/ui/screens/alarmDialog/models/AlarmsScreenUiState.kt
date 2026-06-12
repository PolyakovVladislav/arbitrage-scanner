package dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models

import androidx.compose.runtime.Immutable

@Immutable
data class AlarmsScreenUiState(
    val alarmsWorking: Boolean,
    val marketDataFetchFrequency: String,
    val fundingDataFetchFrequency: String,
    val alarms: List<AlarmDialogUiState>
)
