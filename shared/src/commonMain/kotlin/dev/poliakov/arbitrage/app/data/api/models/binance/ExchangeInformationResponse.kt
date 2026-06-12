package dev.poliakov.arbitrage.app.data.api.models.binance

import kotlinx.serialization.Serializable

@Serializable
data class ExchangeInformationResponse(
    val rateLimits: List<RateLimit> = emptyList()
) {
    @Serializable
    data class RateLimit(
        val rateLimitType: String = "",
        val limit: Int = 0
    )

    companion object {
        const val REQUEST_WEIGHT = "REQUEST_WEIGHT"
    }
}
