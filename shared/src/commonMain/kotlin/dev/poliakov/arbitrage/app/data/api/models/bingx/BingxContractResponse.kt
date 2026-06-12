package dev.poliakov.arbitrage.app.data.api.models.bingx

import kotlinx.serialization.Serializable

@Serializable
data class BingxContractResponse(
    val code: Int,
    val msg: String,
    val data: List<BingxContractData>
) {

    @Serializable
    data class BingxContractData(
        val contractId: String,
        val symbol: String,
        val size: String,
        val quantityPrecision: Int,
        val pricePrecision: Int,
        val feeRate: Double,
        val makerFeeRate: Double,
        val takerFeeRate: Double,
        val tradeMinLimit: Double,
        val tradeMinQuantity: Double,
        val tradeMinUSDT: Double,
        val currency: String,
        val asset: String,
        val status: Int,
        val apiStateOpen: String,
        val apiStateClose: String,
        val ensureTrigger: Boolean,
        val triggerFeeRate: String,
        val brokerState: Boolean,
        val launchTime: Long,
        val maintainTime: Long,
        val offTime: Long,
        val displayName: String
    )
}