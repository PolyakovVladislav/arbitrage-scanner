package dev.poliakov.arbitrage.app.data.dataBase.entities

data class PinnedExchangePairEntity(
    val id: Int = 0,
    val token: String,
    val exchangeName1: String,
    val positionTypeExchange1: String,
    val exchangeName2: String,
    val positionTypeExchange2: String
)
