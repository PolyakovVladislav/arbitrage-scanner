package dev.poliakov.arbitrage.app.data.dataBase.entities

data class AlarmConditionEntity(
    val id: Int = 0,
    // Whether condition is enabled
    val isEnabled: Boolean,
    // Json
    val tokenList: String,
    // Json
    val exchangeList: String,
    // Value for funding spread condition
    val fundingSpreadConditionValue: Double,
    // Math condition as string: "GREATER_THAN", "LESS_THAN", etc.
    val fundingSpreadMathCondition: String,
    // Whether funding spread condition is enabled
    val fundingSpreadConditionEnabled: Boolean,
    // Logical condition between funding and spread conditions: "AND" or "OR"
    val fundingAndSpreadCondition: String,
    // Value for spread condition
    val spreadConditionValue: Double,
    // Math condition for spread: "GREATER_THAN", "LESS_THAN", etc.
    val spreadMathCondition: String,
    // Whether spread condition is enabled
    val spreadConditionEnabled: Boolean
)