package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models

import androidx.compose.runtime.Immutable
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.ui.utils.UiState

@Immutable
data class ExchangeUiState(
    val exchange: String,
    val exchangeName: ExchangeName,
    val positionType: PositionType,
    val fundingFee: UiState<String>,
    val limit: UiState<String>,
    val fundingTimeRate: UiState<String>,
    val fundingClock: UiState<String>,
    val fundingFee24h: UiState<String>,
    val fundingFee2d: UiState<String>,
    val fundingFee3d: UiState<String>,
    val fundingFee7d: UiState<String>,
    val fundingFee14d: UiState<String>,
)