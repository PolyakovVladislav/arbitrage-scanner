package dev.poliakov.arbitrage.app.domain.models.userPreferences

import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName

data class FilterMathConditions(
    val enabledExchanges: List<ExchangeName>,
    val fundingAndSpreadLogicalCondition: LogicalCondition,
    val fundingSpreadCondition: MathConditionAndValue,
    val spreadCondition: MathConditionAndValue,
    val amountTrade24hCondition: MathConditionAndValue,
    val limitsCondition: MathConditionAndValue,
    val fundingSum1Day: MathConditionAndValue,
    val fundingSum2Days: MathConditionAndValue,
    val fundingSum3Days: MathConditionAndValue,
    val fundingSum7Days: MathConditionAndValue,
    val fundingSum14Days: MathConditionAndValue
)
