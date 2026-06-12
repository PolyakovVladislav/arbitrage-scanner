package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType

data class PositionTypeUiState(
    val positionType: PositionType,
    val imageVector: ImageVector,
    val imageVectorTint: Color
)