package dev.poliakov.arbitrage.app.data.dataSource.models.sharedData

import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData

data class SharedFundingHistory(
    val id: Int = 0,
    val exchangeName: ExchangeNameData? = null,
    val token: String = "",
    val list: List<Funding> = emptyList(),
    val updateTimestamp: Long = 0L,
    val earliestSettleTimeSeen: Long? = null,
    val isEarliestSettleTimeInitial: Boolean = false
) {

    data class Funding(
        val cycle: Long = 0L,
        val rate: Float = 0f,
        val settleTime: Long = 0L
    )
}