package dev.poliakov.arbitrage.app.data.dataSource.models.alarms

data class AlarmConditionData(
    val id: Int = 0,
    val isEnabled: Boolean,
    val tokenList: String,
    val exchangeList: String,
    val fundingSpreadConditionValue: Double,
    val fundingSpreadMathCondition: String,
    val fundingSpreadConditionEnabled: Boolean,
    val fundingAndSpreadCondition: String,
    val spreadConditionValue: Double,
    val spreadMathCondition: String,
    val spreadConditionEnabled: Boolean
)