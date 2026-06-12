package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx

data class BingxFundingData(
    val token: String,
    val fundingRate: Float,
    val nextFundingTime: Long,
)