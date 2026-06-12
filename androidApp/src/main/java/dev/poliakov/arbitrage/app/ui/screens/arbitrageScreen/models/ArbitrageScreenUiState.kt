package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models

import androidx.compose.runtime.Immutable
import dev.poliakov.arbitrage.app.ui.utils.UiState

@Immutable
data class ArbitrageScreenUiState(
    val sortingOrder: SortingOrder,
    val searchText: String,
    val isSearchActive: Boolean,
    val exchangePairs: List<UiState<ExchangePairUiState>>,
    val toast: String?,
    val isLoading: Boolean
)
