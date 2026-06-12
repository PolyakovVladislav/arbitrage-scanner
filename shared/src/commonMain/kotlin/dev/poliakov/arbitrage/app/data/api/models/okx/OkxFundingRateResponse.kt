package dev.poliakov.arbitrage.app.data.api.models.okx

import dev.poliakov.arbitrage.app.data.api.models.NullableFloatAsString
import dev.poliakov.arbitrage.app.data.api.models.NullableLongAsString
import kotlinx.serialization.Serializable

@Serializable
data class OkxFundingRateResponse(
    val instId: String,
    @Serializable(with = NullableFloatAsString::class)
    val fundingRate: Float? = null,
    @Serializable(with = NullableLongAsString::class)
    val fundingTime: Long? = null,
    @Serializable(with = NullableLongAsString::class)
    val prevFundingTime: Long? = null
)
