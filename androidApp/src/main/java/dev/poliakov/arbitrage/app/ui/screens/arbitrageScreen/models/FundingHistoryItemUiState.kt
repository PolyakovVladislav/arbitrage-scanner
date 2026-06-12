package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models

import androidx.compose.runtime.Immutable

@Immutable
data class FundingHistoryItemUiState(
    val fundingFee: String,
    val minFundingFee: String,
    val maxFundingFee: String
)