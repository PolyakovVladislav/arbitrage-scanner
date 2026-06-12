package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import dev.poliakov.arbitrage.app.ui.utils.UiState

@Immutable
data class ExchangePairUiState(
    val token: String,
    val pinnedUiState: PinnedUiState,
    val exchangeUiState1: ExchangeUiState,
    val exchangeUiState2: ExchangeUiState,
    val fundingFeeSpread: UiState<String>,
    val fundingFeeSpreadColor: Color,
    val predictedFundingFee8h: UiState<String>,
    val predictedFundingFee8hColor: Color,
    val spread: UiState<String>,
    val spreadColor: Color,
    val fundingFeeSpread24h: String,
    val fundingFeeSpread24hStabilityRate: UiState<String>,
    val fundingFeeSpread2d: String,
    val fundingFeeSpread2dStabilityRate: UiState<String>,
    val fundingFeeSpread3d: String,
    val fundingFeeSpread3dStabilityRate: UiState<String>,
    val fundingFeeSpread7d: String,
    val fundingFeeSpread7dStabilityRate: UiState<String>,
    val fundingFeeSpread14d: String,
    val fundingFeeSpread14dStabilityRate: UiState<String>,
)
