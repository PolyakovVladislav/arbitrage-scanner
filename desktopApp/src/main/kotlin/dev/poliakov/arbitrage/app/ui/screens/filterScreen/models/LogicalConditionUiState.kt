package dev.poliakov.arbitrage.app.ui.screens.filterScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class LogicalConditionUiState(
    val name: String,
    val isSelected: Boolean,
)
