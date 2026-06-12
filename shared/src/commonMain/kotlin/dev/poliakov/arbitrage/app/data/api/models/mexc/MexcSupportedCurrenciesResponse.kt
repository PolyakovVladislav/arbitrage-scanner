package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable

@Serializable
data class MexcSupportedCurrenciesResponse(
    val success: Boolean,
    val code: Int,
    val data: List<String>
)