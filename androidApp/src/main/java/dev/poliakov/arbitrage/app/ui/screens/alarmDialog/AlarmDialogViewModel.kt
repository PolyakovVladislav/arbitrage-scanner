package dev.poliakov.arbitrage.app.ui.screens.alarmDialog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.poliakov.arbitrage.app.domain.AlarmsRepository
import dev.poliakov.arbitrage.app.domain.models.alarms.AlarmCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.LogicalCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.MathCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.TokenAlarmCondition
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.useCases.GetExchangePairListUseCase
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.AlarmDialogUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.ExchangesUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.ExcludedTokensUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.IncludedTokensUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.MathConditionUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class AlarmDialogViewModel(
    private val alarmsRepository: AlarmsRepository,
    private val getExchangePairListUseCase: GetExchangePairListUseCase
) : ViewModel() {

    val alarmDialogUiState: MutableStateFlow<AlarmDialogUiState?> = MutableStateFlow(null)
    private var alarmLoaded = false

    private suspend fun getTokens(): List<String> {
        val snapshot = getExchangePairListUseCase()
        if (snapshot.status == LoadStatus.ERROR) {
            throw IllegalStateException("Token list is empty")
        }
        return snapshot.pairs.distinctBy { it.tokenName }.map { it.tokenName }
    }

    init {
        viewModelScope.launch(Dispatchers.Default) {
            val tokens = getTokens()

            alarmDialogUiState.value = AlarmDialogUiState(
                id = -1,
                includedTokens = IncludedTokensUiState(
                    isAnyChecked = true,
                    searchQuery = "",
                    availableTokens = tokens,
                    selectedTokens = emptyList()
                ),
                excludedTokens = ExcludedTokensUiState(
                    isAnyChecked = true,
                    searchQuery = "",
                    availableTokens = tokens,
                    selectedTokens = emptyList()
                ),
                exchanges = ExchangesUiState(
                    selectedExchanges = ExchangeName.entries.map { it.name },
                    availableExchanges = ExchangeName.entries.map { it.name }
                ),
                fundingSpreadConditionState = MathConditionUiState(
                    value = "0",
                    currentMathCondition = ">",
                    availableMathConditions = MathCondition.entries.map {
                        when (it) {
                            MathCondition.GREATER_THAN -> ">"
                            MathCondition.LESS_THAN -> "<"
                        }
                    },
                    mathConditionEnabled = true
                ),
                selectedFundingAndSpreadCondition = LogicalCondition.OR.name,
                availableLogicalConditions = LogicalCondition.entries.map { it.name },
                spreadConditionState = MathConditionUiState(
                    value = "0",
                    currentMathCondition = ">",
                    availableMathConditions = MathCondition.entries.map {
                        when (it) {
                            MathCondition.GREATER_THAN -> ">"
                            MathCondition.LESS_THAN -> "<"
                        }
                    },
                    mathConditionEnabled = false
                ),
                toast = null,
                closeDialog = false
            )
        }

        viewModelScope.launch(Dispatchers.Default) {
            var previousIncludeSearchQuery = ""
            var previousExcludeSearchQuery = ""
            alarmDialogUiState
                .filterNotNull()
                .debounce(1000)
                .collect { state ->
                    if (state.includedTokens.searchQuery != previousIncludeSearchQuery) {
                        previousIncludeSearchQuery = state.includedTokens.searchQuery
                        val tokens = getTokens()
                        alarmDialogUiState.value = alarmDialogUiState.value?.includedTokens?.copy(
                            availableTokens = tokens.filter {
                                it.contains(
                                    previousIncludeSearchQuery,
                                    ignoreCase = true
                                )
                            }
                        )?.let {
                            alarmDialogUiState.value?.copy(
                                includedTokens = it
                            )
                        }
                    }
                    if (state.excludedTokens.searchQuery != previousIncludeSearchQuery) {
                        previousExcludeSearchQuery = state.excludedTokens.searchQuery
                        val tokens = getTokens()
                        alarmDialogUiState.value = alarmDialogUiState.value?.excludedTokens?.copy(
                            availableTokens = tokens.filter {
                                it.contains(
                                    previousExcludeSearchQuery,
                                    ignoreCase = true
                                )
                            }
                        )?.let {
                            alarmDialogUiState.value?.copy(
                                excludedTokens = it
                            )
                        }
                    }
                }
        }
    }

    fun loadAlarm(id: Int) {
        if (alarmLoaded) {
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val alarmDeferred = async {
                alarmsRepository.alarmsFlow.first()
                    .first { it.id == id }
            }
            val tokensDeferred = async {
                getTokens()
            }

            val alarm = alarmDeferred.await()
            var fundingSpreadCondition: MathConditionUiState? = null
            var spreadCondition: MathConditionUiState? = null
            var includedTokensUiState: IncludedTokensUiState? = null
            var excludedTokensUiState: ExcludedTokensUiState? = null
            var exchangesUiState: ExchangesUiState? = null
            coroutineScope {
                launch {
                    fundingSpreadCondition = MathConditionUiState(
                        value = alarm.fundingSpreadConditionValue.toString(),
                        currentMathCondition =
                            when (alarm.fundingSpreadMathCondition) {
                                MathCondition.GREATER_THAN -> ">"
                                MathCondition.LESS_THAN -> "<"
                            },
                        availableMathConditions = MathCondition.entries.map {
                            when (it) {
                                MathCondition.GREATER_THAN -> ">"
                                MathCondition.LESS_THAN -> "<"
                            }
                        },
                        mathConditionEnabled = alarm.fundingSpreadConditionEnabled
                    )

                    spreadCondition = MathConditionUiState(
                        value = alarm.spreadConditionValue.toString(),
                        currentMathCondition =
                            when (alarm.spreadMathCondition) {
                                MathCondition.GREATER_THAN -> ">"
                                MathCondition.LESS_THAN -> "<"
                            },
                        availableMathConditions = MathCondition.entries.map {
                            when (it) {
                                MathCondition.GREATER_THAN -> ">"
                                MathCondition.LESS_THAN -> "<"
                            }
                        },
                        mathConditionEnabled = alarm.spreadConditionEnabled
                    )

                    exchangesUiState = ExchangesUiState(
                        selectedExchanges = ExchangeName.entries.map { it.name },
                        availableExchanges = ExchangeName.entries.map { it.name }
                    )
                }

                launch {
                    val tokens = tokensDeferred.await()
                    val alarmTokens = alarm.tokens
                    includedTokensUiState = IncludedTokensUiState(
                        isAnyChecked = alarmTokens is TokenAlarmCondition.Any,
                        searchQuery = "",
                        availableTokens = tokens,
                        selectedTokens = if (alarmTokens is TokenAlarmCondition.Tokens) {
                            alarmTokens.list
                        } else {
                            emptyList()
                        }
                    )

                    excludedTokensUiState = ExcludedTokensUiState(
                        isAnyChecked = alarmTokens is TokenAlarmCondition.Any,
                        searchQuery = "",
                        availableTokens = tokens,
                        selectedTokens = if (alarmTokens is TokenAlarmCondition.Any) {
                            alarmTokens.excluded
                        } else {
                            emptyList()
                        }
                    )
                }
            }

            alarmDialogUiState.value = AlarmDialogUiState(
                id = alarm.id,
                includedTokens = includedTokensUiState!!,
                excludedTokens = excludedTokensUiState!!,
                exchanges = exchangesUiState!!,
                fundingSpreadConditionState = fundingSpreadCondition!!,
                selectedFundingAndSpreadCondition = alarm.fundingAndSpreadCondition.name,
                availableLogicalConditions = LogicalCondition.entries.map { it.name },
                spreadConditionState = spreadCondition!!,
                toast = null,
                closeDialog = false
            )
            alarmLoaded = true
        }
    }

    fun onExchangeSelectStateChanged(exchangeName: String, selected: Boolean) {
        alarmDialogUiState.value = alarmDialogUiState.value!!.exchanges.copy(
            selectedExchanges = if (selected) {
                alarmDialogUiState.value!!.exchanges.selectedExchanges.plus(exchangeName)
            } else {
                alarmDialogUiState.value!!.exchanges.selectedExchanges.minus(exchangeName)
            }
        ).let {
            alarmDialogUiState.value?.copy(
                exchanges = it
            )
        }
    }

    fun onFundingSpreadConditionChange(mathCondition: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.fundingSpreadConditionState?.copy(
            currentMathCondition = mathCondition
        )?.let {
            alarmDialogUiState.value?.copy(
                fundingSpreadConditionState = it
            )
        }
    }

    fun onFundingSpreadValueChanged(value: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.fundingSpreadConditionState?.copy(
            value = value
        )?.let {
            alarmDialogUiState.value?.copy(
                fundingSpreadConditionState = it
            )
        }
    }

    fun onLogicalConditionSelected(condition: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.copy(
            selectedFundingAndSpreadCondition = condition
        )
    }

    fun onSpreadConditionChange(mathCondition: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.spreadConditionState?.copy(
            currentMathCondition = mathCondition
        )?.let {
            alarmDialogUiState.value?.copy(
                spreadConditionState = it
            )
        }
    }

    fun onSpreadValueChanged(value: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.spreadConditionState?.copy(
            value = value
        )?.let {
            alarmDialogUiState.value?.copy(
                spreadConditionState = it
            )
        }
    }

    fun onFundingSpreadConditionEnabledChanged(enabled: Boolean) {
        alarmDialogUiState.value = alarmDialogUiState.value?.fundingSpreadConditionState?.copy(
            mathConditionEnabled = enabled
        )?.let {
            alarmDialogUiState.value?.copy(
                fundingSpreadConditionState = it
            )
        }
    }

    fun onSpreadConditionEnabledChanged(enabled: Boolean) {
        alarmDialogUiState.value = alarmDialogUiState.value?.spreadConditionState?.copy(
            mathConditionEnabled = enabled
        )?.let {
            alarmDialogUiState.value?.copy(
                spreadConditionState = it
            )
        }
    }

    fun onIncludeAnyTokenEnabledChanged(enabled: Boolean) {
        alarmDialogUiState.value = alarmDialogUiState.value?.includedTokens?.copy(
            isAnyChecked = enabled
        )?.let {
            alarmDialogUiState.value?.copy(
                includedTokens = it
            )
        }
        alarmDialogUiState.value = alarmDialogUiState.value?.excludedTokens?.copy(
            isAnyChecked = enabled
        )?.let {
            alarmDialogUiState.value?.copy(
                excludedTokens = it
            )
        }
    }

    fun onIncludeSearchTextChanged(text: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.includedTokens?.copy(
            searchQuery = text
        )?.let {
            alarmDialogUiState.value?.copy(
                includedTokens = it
            )
        }
    }

    fun onIncludeTokenSelected(token: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.includedTokens?.copy(
            selectedTokens = alarmDialogUiState.value?.includedTokens?.selectedTokens?.plus(token)
                ?: emptyList()
        )?.let {
            alarmDialogUiState.value?.copy(
                includedTokens = it
            )
        }
    }

    fun onRemoveIncludedToken(token: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.includedTokens?.copy(
            selectedTokens = alarmDialogUiState.value?.includedTokens?.selectedTokens?.minus(token)
                ?: emptyList()
        )?.let {
            alarmDialogUiState.value?.copy(
                includedTokens = it
            )
        }
    }

    fun onExcludedSearchTextChanged(text: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.excludedTokens?.copy(
            searchQuery = text
        )?.let {
            alarmDialogUiState.value?.copy(
                excludedTokens = it
            )
        }
    }

    fun onExcludedTokenSelected(token: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.excludedTokens?.copy(
            selectedTokens = alarmDialogUiState.value?.excludedTokens?.selectedTokens?.plus(token)
                ?: emptyList()
        )?.let {
            alarmDialogUiState.value?.copy(
                excludedTokens = it
            )
        }
    }

    fun onRemoveExcludedToken(token: String) {
        alarmDialogUiState.value = alarmDialogUiState.value?.excludedTokens?.copy(
            selectedTokens = alarmDialogUiState.value?.excludedTokens?.selectedTokens?.minus(token)
                ?: emptyList()
        )?.let {
            alarmDialogUiState.value?.copy(
                excludedTokens = it
            )
        }
    }

    fun onSaveButtonClicked() {
        viewModelScope.launch(Dispatchers.Default) {
            val alarmDomain =
                alarmsRepository.alarmsFlow.first().find { it.id == alarmDialogUiState.value!!.id }
            val alarmUiState = alarmDialogUiState.value!!
            val freeId = alarmsRepository.getAvailableId()
            val neAlarmDomain = AlarmCondition(
                id = alarmDomain?.id ?: freeId,
                isEnabled = alarmDomain?.isEnabled ?: true,
                tokens = when (alarmUiState.includedTokens.isAnyChecked) {
                    true -> TokenAlarmCondition.Any(alarmUiState.excludedTokens.selectedTokens)
                    false -> TokenAlarmCondition.Tokens(
                        list = alarmUiState.includedTokens.selectedTokens,
                    )
                },
                exchanges = alarmUiState.exchanges.selectedExchanges.map { ExchangeName.valueOf(it) },
                fundingSpreadConditionValue = alarmUiState.fundingSpreadConditionState.value.toDouble(),
                fundingSpreadMathCondition = when (alarmUiState.fundingSpreadConditionState.currentMathCondition) {
                    ">" -> MathCondition.GREATER_THAN
                    "<" -> MathCondition.LESS_THAN
                    else -> throw Exception("Unknown math condition")
                },
                fundingSpreadConditionEnabled = alarmUiState.fundingSpreadConditionState.mathConditionEnabled,
                fundingAndSpreadCondition = LogicalCondition.valueOf(alarmUiState.selectedFundingAndSpreadCondition),
                spreadConditionValue = alarmUiState.spreadConditionState.value.toDouble(),
                spreadMathCondition = when (alarmUiState.spreadConditionState.currentMathCondition) {
                    ">" -> MathCondition.GREATER_THAN
                    "<" -> MathCondition.LESS_THAN
                    else -> throw Exception("Unknown math condition")
                },
                spreadConditionEnabled = alarmUiState.spreadConditionState.mathConditionEnabled
            )
            alarmsRepository.removeAlarm(alarmDialogUiState.value!!.id)
            alarmsRepository.addAlarm(neAlarmDomain)
            alarmDialogUiState.value = alarmDialogUiState.value!!.copy(closeDialog = true)
        }
    }
}