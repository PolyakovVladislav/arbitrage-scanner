package dev.poliakov.arbitrage.app.ui.screens.filterScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import dev.poliakov.arbitrage.app.domain.models.alarms.MathCondition
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.userPreferences.FilterMathConditions
import dev.poliakov.arbitrage.app.domain.models.userPreferences.LogicalCondition
import dev.poliakov.arbitrage.app.domain.models.userPreferences.MathConditionAndValue
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.models.ExchangeUiState
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.models.FilterUiState
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.models.LogicalConditionUiState
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.models.MathConditionUiState
import dev.poliakov.arbitrage.extensions.stringPartLeft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class FilterViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val scope: CoroutineScope
) : ViewModel() {

    val filterUiStateFlow = MutableStateFlow<FilterUiState?>(null)

    init {
        viewModelScope.launch {
            userPreferencesRepository.userPreferencesFlow
                .map { it.filterMathConditions.toUiState() }
                .distinctUntilChanged()
                .collect { ui -> filterUiStateFlow.value = ui }
        }
    }

    fun saveFilter() {
        scope.launch {
            userPreferencesRepository.updateFilterConditions(filterUiStateFlow.value!!.toDomain())
        }
    }

    private inline fun updateFilter(crossinline transform: (FilterUiState) -> FilterUiState) {
        viewModelScope.launch {
            filterUiStateFlow.value?.let { current ->
                val updated = transform(current)
                filterUiStateFlow.value = updated
            }
        }
    }

    /* ---------- Exchange filter ---------- */

    fun onExchangeEnabledChanged(exchangeName: String, enabled: Boolean) {
        updateFilter {
            it.copy(
                exchangeUiStateList = it.exchangeUiStateList.map { exchangeUiState ->
                    if (exchangeUiState.name == exchangeName) {
                        exchangeUiState.copy(
                            selected = enabled
                        )
                    } else {
                        exchangeUiState
                    }
                }
            )
        }
    }

    /* ---------- funding-spread ---------- */

    fun onFundingSpreadConditionEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                fundingSpreadCondition = it.fundingSpreadCondition.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onFundingSpreadConditionChange(condition: String) =
        updateFilter {
            it.copy(
                fundingSpreadCondition = it.fundingSpreadCondition.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onFundingSpreadValueChanged(value: String) =
        updateFilter {
            it.copy(
                fundingSpreadCondition = it.fundingSpreadCondition.copy(
                    value = value
                )
            )
        }


    /* ---------- logical condition for spread and funding ---------- */

    fun onLogicalConditionSelected(
        selectedLogicalConditionUiState: LogicalConditionUiState,
        enabled: Boolean
    ) {
        updateFilter {
            it.copy(
                logicalCondition = it.logicalCondition.map { logicalConditionUiState ->
                    if (logicalConditionUiState.name == selectedLogicalConditionUiState.name) {
                        logicalConditionUiState.copy(
                            isSelected = enabled
                        )
                    } else {
                        logicalConditionUiState.copy(
                            isSelected = !enabled
                        )
                    }
                }
            )
        }
    }

    /* ---------- spread ---------- */

    fun onSpreadConditionEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                spreadCondition = it.spreadCondition.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onSpreadConditionChange(condition: String) =
        updateFilter {
            it.copy(
                spreadCondition = it.spreadCondition.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onSpreadValueChanged(value: String) =
        updateFilter {
            it.copy(
                spreadCondition = it.spreadCondition.copy(
                    value = value
                )
            )
        }

    /* ---------- Amount trade 24h ---------- */

    fun onAmountTrade24hConditionEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                amountTrade24hConditions = it.amountTrade24hConditions.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onAmountTrade24hConditionChange(condition: String) =
        updateFilter {
            it.copy(
                amountTrade24hConditions = it.amountTrade24hConditions.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onAmountTrade24hValueChanged(value: String) =
        updateFilter {
            it.copy(
                amountTrade24hConditions = it.amountTrade24hConditions.copy(
                    value = value
                )
            )
        }

    /* ---------- limits ---------- */

    fun onLimitsConditionEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                limitsCondition = it.limitsCondition.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onLimitsConditionChange(condition: String) =
        updateFilter {
            it.copy(
                limitsCondition = it.limitsCondition.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onLimitsValueChanged(value: String) =
        updateFilter {
            it.copy(
                limitsCondition = it.limitsCondition.copy(
                    value = value
                )
            )
        }

    /* ---------- funding-sum 24 h ---------- */

    fun onFundingSum1DayEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                fundingSum24h = it.fundingSum24h.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onFundingSum1DayConditionChange(condition: String) =
        updateFilter {
            it.copy(
                fundingSum24h = it.fundingSum24h.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onFundingSum1DayValueChanged(value: String) =
        updateFilter {
            it.copy(
                fundingSum24h = it.fundingSum24h.copy(
                    value = value
                )
            )
        }

    /* ---------- funding-sum 2 days ---------- */

    fun onFundingSum2DaysEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                fundingSum2Days = it.fundingSum2Days.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onFundingSum2DaysConditionChange(condition: String) =
        updateFilter {
            it.copy(
                fundingSum2Days = it.fundingSum2Days.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onFundingSum2DaysValueChanged(value: String) =
        updateFilter {
            it.copy(
                fundingSum2Days = it.fundingSum2Days.copy(
                    value = value
                )
            )
        }

    /* ---------- funding-sum 3 days ---------- */

    fun onFundingSum3DaysEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                fundingSum3Days = it.fundingSum3Days.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onFundingSum3DaysConditionChange(condition: String) =
        updateFilter {
            it.copy(
                fundingSum3Days = it.fundingSum3Days.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onFundingSum3DaysValueChanged(value: String) =
        updateFilter {
            it.copy(
                fundingSum3Days = it.fundingSum3Days.copy(
                    value = value
                )
            )
        }

    /* ---------- funding-sum 7 days ---------- */

    fun onFundingSum7DaysEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                fundingSum7Days = it.fundingSum7Days.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onFundingSum7DaysConditionChange(condition: String) =
        updateFilter {
            it.copy(
                fundingSum7Days = it.fundingSum7Days.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onFundingSum7DaysValueChanged(value: String) =
        updateFilter {
            it.copy(
                fundingSum7Days = it.fundingSum7Days.copy(
                    value = value
                )
            )
        }

    /* ---------- funding-sum 14 days ---------- */

    fun onFundingSum14DaysEnabledChanged(isEnabled: Boolean) =
        updateFilter {
            it.copy(
                fundingSum14Days = it.fundingSum14Days.copy(
                    mathConditionEnabled = isEnabled
                )
            )
        }

    fun onFundingSum14DaysConditionChange(condition: String) =
        updateFilter {
            it.copy(
                fundingSum14Days = it.fundingSum14Days.copy(
                    currentMathCondition = condition
                )
            )
        }

    fun onFundingSum14DaysValueChanged(value: String) =
        updateFilter {
            it.copy(
                fundingSum14Days = it.fundingSum14Days.copy(
                    value = value
                )
            )
        }

    private fun FilterMathConditions.toUiState(): FilterUiState {

        fun MathConditionAndValue.toUiState(isPercentage: Boolean): MathConditionUiState {
            val value = if (isPercentage) value.times(100) else value
            val stringValue =
                if (value % 1.0 != 0.0) value.toString() else value.toString().stringPartLeft("\\.")

            return MathConditionUiState(
                mathConditionEnabled = isEnabled,
                units = if (isPercentage) "%" else "$",
                currentMathCondition = when (mathCondition) {
                    MathCondition.GREATER_THAN -> ">"
                    MathCondition.LESS_THAN -> "<"
                },
                availableMathConditions = listOf(">", "<"),
                value = stringValue
            )
        }

        fun List<ExchangeName>.toUiState(): List<ExchangeUiState> =
            ExchangeName.entries.map { exchange ->
                ExchangeUiState(
                    name = exchange.name,
                    selected = any { it == exchange }
                )
            }

        fun LogicalCondition.toUiState(): List<LogicalConditionUiState> =
            LogicalCondition.entries.map { condition ->
                LogicalConditionUiState(
                    name = condition.name,
                    isSelected = this == condition
                )
            }

        return FilterUiState(
            exchangeUiStateList = enabledExchanges.toUiState(),
            logicalCondition = fundingAndSpreadLogicalCondition.toUiState(),
            fundingSpreadCondition = fundingSpreadCondition.toUiState(true),
            spreadCondition = spreadCondition.toUiState(true),
            amountTrade24hConditions = amountTrade24hCondition.toUiState(false),
            limitsCondition = limitsCondition.toUiState(false),
            fundingSum24h = fundingSum1Day.toUiState(true),
            fundingSum2Days = fundingSum2Days.toUiState(true),
            fundingSum3Days = fundingSum3Days.toUiState(true),
            fundingSum7Days = fundingSum7Days.toUiState(true),
            fundingSum14Days = fundingSum14Days.toUiState(true)
        )
    }

    private fun FilterUiState.toDomain(): FilterMathConditions {

        fun MathConditionUiState.toDomain(isPercentage: Boolean): MathConditionAndValue =
            MathConditionAndValue(
                isEnabled = mathConditionEnabled,
                mathCondition = when (currentMathCondition) {
                    ">" -> MathCondition.GREATER_THAN
                    "<" -> MathCondition.LESS_THAN
                    else -> MathCondition.GREATER_THAN
                },
                value = if (isPercentage) value.toDoubleOrNull()?.div(100)
                    ?: 0.0 else value.toDoubleOrNull() ?: 0.0
            )

        fun List<ExchangeUiState>.toDomain(): List<ExchangeName> =
            filter { it.selected }
                .map { ExchangeName.valueOf(it.name) }

        fun List<LogicalConditionUiState>.toDomain(): LogicalCondition =
            LogicalCondition.valueOf(
                this.first { it.isSelected }.name
            )

        return FilterMathConditions(
            enabledExchanges = exchangeUiStateList.toDomain(),
            fundingAndSpreadLogicalCondition = logicalCondition.toDomain(),
            fundingSpreadCondition = fundingSpreadCondition.toDomain(true),
            spreadCondition = spreadCondition.toDomain(true),
            amountTrade24hCondition = amountTrade24hConditions.toDomain(false),
            limitsCondition = limitsCondition.toDomain(false),
            fundingSum1Day = fundingSum24h.toDomain(true),
            fundingSum2Days = fundingSum2Days.toDomain(true),
            fundingSum3Days = fundingSum3Days.toDomain(true),
            fundingSum7Days = fundingSum7Days.toDomain(true),
            fundingSum14Days = fundingSum14Days.toDomain(true)
        )
    }
}