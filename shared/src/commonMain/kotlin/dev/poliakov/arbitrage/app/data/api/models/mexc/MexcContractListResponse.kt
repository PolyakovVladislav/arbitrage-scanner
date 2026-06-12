package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable

@Serializable
data class MexcContractListResponse(
    val success: Boolean,
    val code: Int,
    val data: List<MexcContract>
) {

    //All risk limit fields removed because in response they might be different for each contract
    @Serializable
    data class MexcContract(
        val symbol: String? = null,
//        val displayName: String? = null,
//        val displayNameEn: String? = null,
//        val positionOpenType: Int? = null,
//        val baseCoin: String? = null,
//        val quoteCoin: String? = null,
//        val baseCoinName: String? = null,
//        val quoteCoinName: String? = null,
//        val futureType: Int? = null,
//        val settleCoin: String? = null,
        val contractSize: Double? = null,
//        val minLeverage: Int? = null,
//        val maxLeverage: Int? = null,
//        val countryConfigContractMaxLeverage: Int? = null,
//        val priceScale: Int? = null,
//        val volScale: Int? = null,
//        val amountScale: Int? = null,
//        val priceUnit: Double? = null,
//        val volUnit: Int? = null,
//        val minVol: Int? = null,
        val maxVol: Int? = null,
//        val bidLimitPriceRate: Double? = null,
//        val askLimitPriceRate: Double? = null,
//        val takerFeeRate: Double? = null,
//        val makerFeeRate: Double? = null,
//        val maintenanceMarginRate: Double? = null,
//        val initialMarginRate: Double? = null,
//        val priceCoefficientVariation: Double? = null,
//        val indexOrigin: List<String>? = null,
//        val state: Int? = null,
//        val isNew: Boolean? = null,
//        val isHot: Boolean? = null,
//        val isHidden: Boolean? = null,
//        val conceptPlate: List<String>? = null,
//        val conceptPlateId: List<Int>? = null,
//        val maxNumOrders: List<Int>? = null,
//        val marketOrderMaxLevel: Int? = null,
//        val marketOrderPriceLimitRate1: Double? = null,
//        val marketOrderPriceLimitRate2: Double? = null,
//        val triggerProtect: Double? = null,
//        val appraisal: Int? = null,
//        val showAppraisalCountdown: Int? = null,
//        val automaticDelivery: Int? = null,
//        val apiAllowed: Boolean? = null,
//        val depthStepList: List<String>? = null,
//        val limitMaxVol: Long? = null,
//        val threshold: Int? = null,
//        val baseCoinIconUrl: String? = null,
//        val id: Int? = null,
//        val vid: String? = null,
//        val baseCoinId: String? = null,
//        val createTime: Long? = null,
//        val openingTime: Long? = null,
//        val openingCountdownOption: Int? = null,
//        val showBeforeOpen: Boolean? = null,
//        val isMaxLeverage: Boolean? = null,
//        val isZeroFeeRate: Boolean? = null,
//        val isZeroFeeSymbol: Boolean? = null
    )
}