package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class PinnedUiState(
    val pinId: Int?,
    val isPinned: Boolean
)