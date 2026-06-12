package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable


@Serializable
data class MexcTickersResponse(
    val success: Boolean,
    val data: List<MexcTickerData>
) {

    @Serializable
    data class MexcTickerData(
//        val contractId: Int,
        val symbol: String,
        val lastPrice: Float,
        val bid1: Double? = null,
        val ask1: Double? = null,
//        val volume24: Long,
        val amount24: Double,
//        val holdVol: Long,
//        val lower24Price: Float,
//        val high24Price: Float,
//        val riseFallRate: Float,
//        val riseFallValue: Float,
        val indexPrice: Float? = null,
//        val fairPrice: Float? = null,
        val fundingRate: Float? = null,
//        val maxBidPrice: Float? = null,
//        val minAskPrice: Float? = null,
        val timestamp: Long,
//        val riseFallRates: RiseFallRates,
//        val riseFallRatesOfTimezone: List<Float>
    ) {

        @Serializable
        data class RiseFallRates(
            val zone: String,
            val r: Double? = null,
            val v: Double? = null,
            val r7: Double? = null,
            val r30: Double? = null,
            val r90: Double? = null,
            val r180: Double? = null,
            val r365: Double? = null
        )
    }
}

