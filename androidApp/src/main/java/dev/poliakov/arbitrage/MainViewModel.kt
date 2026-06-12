package dev.poliakov.arbitrage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import dev.poliakov.arbitrage.app.domain.useCases.fundingHistory.FetchFundingsHistoryUseCase
import dev.poliakov.arbitrage.log.logDebug
import kotlinx.coroutines.launch

class MainViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val backgroundWorkFetchScheduler: BackgroundWorkFetchScheduler,
    private val fetchFundingsHistoryUseCase: FetchFundingsHistoryUseCase,
) : ViewModel() {

    private val tag = "MainViewModel"

    val userPreferencesRepositoryFlow = userPreferencesRepository.userPreferencesFlow

    override fun onCleared() {
        backgroundWorkFetchScheduler.scheduleBackgroundFundingHistorySync()
        logDebug(tag) { "onCleared" }
        super.onCleared()
    }

    fun fetchFundingsHistory() {
        backgroundWorkFetchScheduler.cancelBackgroundFundingHistorySync()
        viewModelScope.launch {
            fetchFundingsHistoryUseCase()
        }
        backgroundWorkFetchScheduler.scheduleDataCleanup()
    }


    fun updateRequestBatteryOptimizationTimestamp() {
        viewModelScope.launch {
            userPreferencesRepository.updateRequestBatteryOptimizationTimestamp(System.currentTimeMillis())
        }
    }
}


