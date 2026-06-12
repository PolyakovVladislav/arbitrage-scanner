package dev.poliakov.arbitrage.app.data.dataBase.entities

data class AlarmTriggeredRecordEntity(
    val id: Int = 0,
    val alarmConditionId: Int,
    val token: String,
    val exchangeOne: String,
    val exchangeOnePositionType: String,
    val exchangeTwo: String,
    val exchangeTwoPositionType: String,
    val timestamp: Long,
    val fundingSpread: Float?,
    val spread: Float
)
