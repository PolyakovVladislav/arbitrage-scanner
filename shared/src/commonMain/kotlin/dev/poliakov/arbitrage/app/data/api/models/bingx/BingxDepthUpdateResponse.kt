package dev.poliakov.arbitrage.app.data.api.models.bingx

import kotlinx.serialization.Serializable

@Serializable
data class BingxDepthUpdateResponse(
    val ts: Long,
    val data: DepthData
) {
    @Serializable
    data class DepthData(
        val bids: List<List<String>>,
        val asks: List<List<String>>
    )
}
