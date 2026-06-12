package dev.poliakov.arbitrage.app.data.api.models.lbank

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class KlineResponse(
    val dataWrapper: List<Candle>,
    val msg: String,
    val status: Int,
    val success: Boolean
) {

    @Serializable
    data class Candle(
//        @SerialName("Volume") val volume: String,
        @SerialName("OpenPrice") val openPrice: String,
//        @SerialName("Turnover") val turnover: String,
        @SerialName("BeginTime") val beginTime: Long,
//        @SerialName("LowestPrice") val lowestPrice: String,
//        @SerialName("HighestPrice") val highestPrice: String,
//        @SerialName("PeriodID") val periodID: String,
//        @SerialName("InstrumentID") val instrumentID: String,
//        @SerialName("ClosePrice") val closePrice: String,
//        @SerialName("ExchangeID") val exchangeID: String
    )
}
