package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable

@Serializable
data class KlineResponse(
    val success: Boolean,
    val code: Int,
    val data: KlineData? = null,
    val message: String? = null
) {

    @Serializable
    data class KlineData(
        val time: List<Long>,
        val open: List<Double>,
//        val close: List<Double>,
//        val high: List<Double>,
//        val low: List<Double>,
//        val vol: List<Double>,
//        val amount: List<Double>,
//        val realOpen: List<Double>,
//        val realClose: List<Double>,
//        val realHigh: List<Double>,
//        val realLow: List<Double>
    )
}