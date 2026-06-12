package dev.poliakov.arbitrage.app.data.api.models.gate

import dev.poliakov.arbitrage.app.data.api.models.DoubleAsString
import kotlinx.serialization.Serializable

@Serializable
data class OrderBookResponse(
    val event: String,
    val result: Result
) {

    @Serializable
    data class Result(
        val asks: List<Level>? = null,
        val bids: List<Level>? = null,
        val t: Long? = null
    ) {

        @Serializable
        data class Level(
            @Serializable(with = DoubleAsString::class)
            val p: Double,
            val s: Int
        )
    }
}
