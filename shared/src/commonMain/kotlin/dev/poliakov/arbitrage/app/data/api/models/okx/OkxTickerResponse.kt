package dev.poliakov.arbitrage.app.data.api.models.okx

import dev.poliakov.arbitrage.app.data.api.models.NullableDoubleAsString
import kotlinx.serialization.Serializable

@Serializable
data class OkxTickerResponse(
    val instId: String,
    @Serializable(with = NullableDoubleAsString::class)
    val last: Double? = null,
    @Serializable(with = NullableDoubleAsString::class)
    val askPx: Double? = null,
    @Serializable(with = NullableDoubleAsString::class)
    val bidPx: Double? = null,
    @Serializable(with = NullableDoubleAsString::class)
    val volCcy24h: Double? = null
)
