package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models

import dev.poliakov.arbitrage.app.ui.utils.ColoredUiState

data class ExchangePairUiState(
    val selectedTabIndex: Int,
    val token: String,
    val pinnedUiState: PinnedUiState,
    val isAlarmSet: Boolean,
    val exchangeUiState1: ExchangeUiState,
    val exchangeUiState2: ExchangeUiState,
    val nextFundingFeeSpread: ColoredUiState<String>,
    val predictedFundingFee8h: ColoredUiState<String>,
)