package dev.poliakov.arbitrage.app.data.dataBase.entities

data class LimitsCacheEntity(
    val id: Int = 0,
    val token: String,
    val exchangeName: String,
    val limitLong: Double,
    val limitShort: Double,
    val timestamp: Long
)
