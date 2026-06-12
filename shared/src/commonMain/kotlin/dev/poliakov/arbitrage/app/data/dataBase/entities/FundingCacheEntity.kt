package dev.poliakov.arbitrage.app.data.dataBase.entities

data class FundingCacheEntity(
    val id: Int = 0,
    val token: String,
    val exchangeName: String,
    val fundingRate: Double,
    val fundingCycle: Long,
    val nextSettleTime: Long,
    val timestamp: Long
)
