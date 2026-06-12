package dev.poliakov.arbitrage.app.data.dataSource.models.alarms

data class AlarmTriggeredRecordsData(
    val id: Int,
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