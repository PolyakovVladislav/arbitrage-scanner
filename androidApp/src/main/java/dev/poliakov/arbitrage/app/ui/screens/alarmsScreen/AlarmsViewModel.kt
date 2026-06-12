package dev.poliakov.arbitrage.app.ui.screens.alarmsScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.poliakov.arbitrage.app.domain.AlarmsRepository
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import dev.poliakov.arbitrage.app.domain.models.alarms.MathCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.TokenAlarmCondition
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models.AlarmItemUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models.AlarmsScreenUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models.MathConditionUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

class AlarmsViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val alarmsRepository: AlarmsRepository
) : ViewModel() {

    val alarmsScreenUiState: MutableStateFlow<AlarmsScreenUiState?> = MutableStateFlow(null)

    init {
        viewModelScope.launch {
            combine(
                userPreferencesRepository.userPreferencesFlow,
                alarmsRepository.alarmsFlow
            ) { userPreferences, alarms ->
                AlarmsScreenUiState(
                    backgroundDataFetching = userPreferences.backgroundDataFetching,
                    marketDataFetchFrequency = userPreferences.marketDataFetchFrequency.inWholeMinutes.toString(),
                    fundingDataFetchFrequency = userPreferences.fundingDataFetchFrequency.inWholeMinutes.toString(),
                    alarms = alarms.map { alarmCondition ->
                        val alarmTokens = alarmCondition.tokens
                        AlarmItemUiState(
                            id = alarmCondition.id,
                            isEnabled = alarmCondition.isEnabled,
                            tokens = when (alarmTokens) {
                                is TokenAlarmCondition.Any -> "Any"
                                is TokenAlarmCondition.Tokens -> alarmTokens.list.joinToString(
                                    ", "
                                )
                            },
                            excludedTokens = when (alarmTokens) {
                                is TokenAlarmCondition.Any -> alarmTokens.excluded.joinToString(
                                    ", "
                                )

                                is TokenAlarmCondition.Tokens -> "None"
                            },
                            exchanges = alarmCondition.exchanges.joinToString(", ") { it.toString() },
                            fundingSpreadConditionState = MathConditionUiState(
                                mathConditionEnabled = alarmCondition.fundingSpreadConditionEnabled,
                                mathCondition = when (alarmCondition.fundingSpreadMathCondition) {
                                    MathCondition.GREATER_THAN -> ">"
                                    MathCondition.LESS_THAN -> "<"
                                },
                                value = alarmCondition.fundingSpreadConditionValue.toString()
                            ),
                            fundingAndSpreadCondition = alarmCondition.fundingAndSpreadCondition.name,
                            spreadConditionState = MathConditionUiState(
                                mathConditionEnabled = alarmCondition.spreadConditionEnabled,
                                mathCondition = when (alarmCondition.spreadMathCondition) {
                                    MathCondition.GREATER_THAN -> ">"
                                    MathCondition.LESS_THAN -> "<"
                                },
                                value = alarmCondition.spreadConditionValue.toString()
                            )
                        )
                    },
                    toast = null
                )
            }.collect {
                alarmsScreenUiState.value = it
            }
        }
    }

    fun onAlarmsSwitchClicked(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateBackgroundDataFetching(enabled)
        }
    }

    fun onAlarmSwitchClicked(id: Int, isEnabled: Boolean) {
        viewModelScope.launch {
            alarmsRepository.updateAlarmEnabled(id, isEnabled)
        }
    }

    fun onMarketDataFetchFrequencyChange(value: String) {
        viewModelScope.launch {
            try {
                userPreferencesRepository.updateMarketDataFetchFrequency(value.toLong().minutes)
            } catch (e: NumberFormatException) {
                alarmsScreenUiState.value = alarmsScreenUiState.value?.copy(toast = e.message)
            }
        }
    }

    fun onFundingDataFetchFrequencyChange(value: String) {
        viewModelScope.launch {
            try {
                userPreferencesRepository.updateFundingDataFetchFrequency(value.toLong().minutes)
            } catch (e: NumberFormatException) {
                alarmsScreenUiState.value = alarmsScreenUiState.value?.copy(toast = e.message)
            }
        }
    }

    fun onDeleteAlarmClicked(alarmUiState: AlarmItemUiState) {
        viewModelScope.launch {
            alarmsRepository.removeAlarm(alarmUiState.id)
        }
    }
}