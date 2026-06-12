package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.userPreferences.FilterMathConditions
import dev.poliakov.arbitrage.app.domain.models.userPreferences.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration

interface UserPreferencesRepository {
    val userPreferencesFlow: Flow<UserPreferences>

    suspend fun insertUserPreferences(userPreferences: UserPreferences)
    suspend fun updateBackgroundDataFetching(value: Boolean)
    suspend fun updateMarketDataFetchFrequency(value: Duration)
    suspend fun updateFundingDataFetchFrequency(value: Duration)
    suspend fun updateLastMarketDataFetch(timestamp: LocalDateTime)
    suspend fun updateLastFundingDataFetch(timestamp: LocalDateTime)
    suspend fun updateFilterConditions(filterMathConditions: FilterMathConditions)
    suspend fun updateBingxApiCredentials(publicKey: String, secretKey: String)
    suspend fun updateRequestBatteryOptimizationTimestamp(timestamp: Long)
    suspend fun initializeUserPreferences()
    suspend fun isInitialized(): Boolean
}