package dev.poliakov.arbitrage.app.data.api.models.bingx

import dev.poliakov.arbitrage.app.data.api.models.DoubleAsString
import kotlinx.serialization.Serializable

@Serializable
data class BingxKlinesResponse(
    val code: Int,
    val msg: String,
    val data: List<BingxKlineData>
) {
    @Serializable
    data class BingxKlineData(
        @Serializable(with = DoubleAsString::class)
        val open: Double,
        val time: Long
    )
}
