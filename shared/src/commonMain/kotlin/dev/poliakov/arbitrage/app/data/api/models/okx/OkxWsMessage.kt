package dev.poliakov.arbitrage.app.data.api.models.okx

import kotlinx.serialization.Serializable

@Serializable
data class OkxWsMessage(
    val event: String? = null,
    val data: List<OkxOrderBookResponse> = emptyList()
)
