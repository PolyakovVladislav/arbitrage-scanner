package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models

import dev.poliakov.arbitrage.app.ui.utils.ColoredUiState
import dev.poliakov.arbitrage.app.ui.utils.UiState

data class SpreadsUiState(
    val openSpread: ColoredUiState<String>,
    val closeSpread: ColoredUiState<String>,
    val realtimeSpreadChartData: ChartData,
    val shortAsk: UiState<String>,
    val shortBid: UiState<String>,
    val longAsk: UiState<String>,
    val longBid: UiState<String>
)