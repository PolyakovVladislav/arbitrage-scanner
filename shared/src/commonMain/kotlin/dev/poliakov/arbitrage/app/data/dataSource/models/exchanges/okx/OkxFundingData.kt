package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx

data class OkxFundingData(
    val token: String,
    val fundingRate: Float,
    val fundingTime: Long,
    val fundingTimeRate: Long
)
