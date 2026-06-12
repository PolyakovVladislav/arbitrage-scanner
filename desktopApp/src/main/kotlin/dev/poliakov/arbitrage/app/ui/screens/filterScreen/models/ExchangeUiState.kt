package dev.poliakov.arbitrage.app.ui.screens.filterScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class ExchangeUiState(
    val name: String,
    val selected: Boolean,
)