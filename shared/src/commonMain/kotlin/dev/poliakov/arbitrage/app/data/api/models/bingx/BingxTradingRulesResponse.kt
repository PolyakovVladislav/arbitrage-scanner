package dev.poliakov.arbitrage.app.data.api.models.bingx

import kotlinx.serialization.Serializable

@Serializable
data class BingxTradingRulesResponse(
    val code: Int,
    val msg: String,
//    val timestamp: Long,
    val data: BingxTradingRulesData? = null
) {
    @Serializable
    data class BingxTradingRulesData(
        val minSizeCoin: String,
        val minSizeUsd: String,
        val maxNumOrder: String,
        val protectionThreshold: String,
        val buyMaxPrice: String,
        val buyMinPrice: String,
        val sellMaxPrice: String,
        val sellMinPrice: String,
//        val marketRatio: String
    )
}
