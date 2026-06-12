package dev.poliakov.arbitrage.app.data.api.models.lbank

import kotlinx.serialization.Serializable

@Serializable
data class InstrumentResponse(
    val dataWrapper: DataWrapper? = null,
    val msg: String,
    val sourceUrl: String,
    val status: Int,
    val success: Boolean
) {

    @Serializable
    data class DataWrapper(
//        val fundingRateTimestamp: Long? = null,
//        val isMarketAcount: Int? = null,
//        val openingTime: Long? = null,
//        val onTime: Long? = null,
//        val shortMaintenanceMarginRate: String? = null,
//        val state: Int? = null,
//        val markedPrice: String? = null,
//        val longMaxLeverage: Int? = null,
//        val shortMaintenanceMarginQuickAmount: String? = null,
        val shortLastAmount: String,
        val longLastAmount: String,
//        val calMarkedPrice: String? = null,
//        val longMaintenanceMarginRate: String? = null,
//        val shortMaxLeverage: Int? = null,
//        val nextFundingRateTimestamp: Long? = null,
//        val longMaintenanceMarginQuickAmount: String? = null,
//        val forbidTrade: Boolean? = null,
//        val defaultPositionType: String? = null,
//        val lastPrice: String? = null,
//        val fundingRate: String? = null
    )
}

