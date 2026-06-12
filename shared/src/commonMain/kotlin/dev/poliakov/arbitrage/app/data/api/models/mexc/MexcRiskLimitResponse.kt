package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable

@Serializable
data class MexcRiskLimitResponse(
    val level: Int,
    val maxVol: Long,
    val mmr: Double,
    val imr: Double,
    val maxLeverage: Int
)