package dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences

import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import kotlinx.serialization.Serializable

@Serializable
data class FilterMathConditionsData(
    val enabledExchanges: List<ExchangeNameData> = ExchangeNameData.entries.toList(),
    val fundingAndSpreadLogicalCondition: LogicalConditionData = LogicalConditionData.OR,
    val fundingSpreadCondition: MathConditionAndValueData = getDefaultMathCondition(),
    val spreadCondition: MathConditionAndValueData = getDefaultMathCondition(),
    val limitsCondition: MathConditionAndValueData = getDefaultMathCondition(),
    val amountTrade24hCondition: MathConditionAndValueData = getDefaultMathCondition(),
    val fundingSum1Day: MathConditionAndValueData = getDefaultMathCondition(),
    val fundingSum2Days: MathConditionAndValueData = getDefaultMathCondition(),
    val fundingSum3Days: MathConditionAndValueData = getDefaultMathCondition(),
    val fundingSum7Days: MathConditionAndValueData = getDefaultMathCondition(),
    val fundingSum14Days: MathConditionAndValueData = getDefaultMathCondition()
)

private fun getDefaultMathCondition(): MathConditionAndValueData {
    return MathConditionAndValueData(
        isEnabled = false,
        mathCondition = MathConditionData.GREATER_THAN,
        value = 0.0
    )
}