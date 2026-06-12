package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models

import dev.poliakov.arbitrage.app.ui.utils.ColoredUiState
import dev.poliakov.arbitrage.app.ui.utils.UiState

data class ExchangeUiState(
    val exchangeName: String,
    val positionTypeUiState: PositionTypeUiState,
    val amount24h: ColoredUiState<String>,
    val fundingFee: String,
    val fundingTimeRate: UiState<String>,
    val fundingClock: UiState<String>,
    val limit: UiState<String>
)