package dev.poliakov.arbitrage.app.data.api.models.okx

import kotlinx.serialization.Serializable

@Serializable
data class OkxEnvelope<T>(
    val code: String,
    val msg: String = "",
    val data: List<T> = emptyList()
)

@Serializable
data class OkxStatusEnvelope(
    val code: String,
    val msg: String = ""
)
