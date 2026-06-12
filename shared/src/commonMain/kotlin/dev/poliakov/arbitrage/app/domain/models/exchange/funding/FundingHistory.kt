package dev.poliakov.arbitrage.app.domain.models.exchange.funding

import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import kotlinx.serialization.Serializable

data class FundingHistory(
    val id: Int,
    val exchangeName: ExchangeName,
    val token: String,
    val list: List<Funding>,
    val updateTimestamp: Long,
    val earliestSettleTimeSeen: Long?,
    val isEarliestSettleTimeInitial: Boolean
) {

    @Serializable
    data class Funding(
        val cycle: Long, //millis
        val rate: Float, //absolute value
        val settleTime: Long,
    )
}