package dev.poliakov.arbitrage.app.data.api.models.lbank

import dev.poliakov.arbitrage.app.data.api.models.NullableDoubleAsString
import dev.poliakov.arbitrage.app.data.api.models.NullableFloatAsString
import kotlinx.serialization.Serializable

@Serializable
data class LBankFuturesMarketDataResponse(
    val data: List<LBankMarketData>,
    val msg: String,
    val success: Boolean
) {

    @Serializable
    data class LBankMarketData(
        val symbol: String,
//        val highestPrice: String? = null,
//        val underlyingPrice: String? = null,
//        val lowestPrice: String? = null,
//        val openPrice: String,
//        val positionFeeRate: String? = null,
//        val volume: String,
//        val markedPrice: String? = null,
        @Serializable(with = NullableDoubleAsString::class)
        val turnover: Double? = null,
        val positionFeeTime: Int,
        @Serializable(with = NullableDoubleAsString::class)
        val lastPrice: Double? = null,
        val nextFeeTime: Long,
        @Serializable(with = NullableFloatAsString::class)
        val fundingRate: Float? = null
    )
}
