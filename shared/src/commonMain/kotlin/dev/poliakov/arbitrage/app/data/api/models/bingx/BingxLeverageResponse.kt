package dev.poliakov.arbitrage.app.data.api.models.bingx

import kotlinx.serialization.Serializable

@Serializable
data class BingxLeverageResponse(
    val code: Int,
    val msg: String,
    val data: LeverageData? = null // объект, не список
) {

    @Serializable
    data class LeverageData(
        val symbol: String,
        val longLeverage: Int,
        val shortLeverage: Int,
        val maxLongLeverage: Int,
        val maxShortLeverage: Int,
        val availableLongVol: String,
        val availableShortVol: String,
        val availableLongVal: String,
        val availableShortVal: String,
        val maxPositionLongVal: String,
        val maxPositionShortVal: String
    )
}
