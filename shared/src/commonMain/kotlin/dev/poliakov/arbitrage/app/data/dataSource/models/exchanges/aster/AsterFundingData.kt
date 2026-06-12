package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster

data class AsterFundingData(
    val token: String,
    val fundingRate: Float,
    val nextFundingTime: Long
)
