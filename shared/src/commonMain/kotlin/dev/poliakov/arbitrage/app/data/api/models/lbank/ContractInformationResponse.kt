package dev.poliakov.arbitrage.app.data.api.models.lbank

import kotlinx.serialization.Serializable

@Serializable
data class ContractInformationResponse(
    val data: List<ContractInformation>,
    val error_code: Int,
    val msg: String,
    val result: String,
    val success: Boolean
) {

    @Serializable
    data class ContractInformation(
//        val priceLimitUpperValue: Double,
        val symbol: String,
//        val volumeTick: Double,
//        val indexPrice: String,
//        val minOrderVolume: String,
        val priceTick: Double,
//        val maxOrderVolume: String,
//        val baseCurrency: String,
//        val maxLeverage: Int,
//        val volumeMultiple: Double,
//        val exchangeID: String,
//        val priceCurrency: String,
//        val priceLimitLowerValue: Double,
//        val clearCurrency: String,
//        val symbolName: String,
//        val defaultLeverage: Double,
//        val minOrderCost: String
    )
}