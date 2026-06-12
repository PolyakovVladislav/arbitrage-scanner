package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.FilterMathConditionsData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.UserPreferencesData
import kotlinx.coroutines.flow.Flow

interface UserPreferencesDataSource {

    val userPreferencesFlow: Flow<UserPreferencesData>
    suspend fun updateBackgroundDataFetching(value: Boolean)
    suspend fun insertUserPreferences(userPreferencesData: UserPreferencesData)
    suspend fun updateMarketDataFetchFrequency(value: Long)
    suspend fun updateFundingDataFetchFrequency(value: Long)
    suspend fun updateLastMarketDataFetch(value: Long)
    suspend fun updateLastFundingDataFetch(value: Long)
    suspend fun updateFilterMathConditions(filterMathConditionsData: FilterMathConditionsData)
    suspend fun updateBingxApiCredentials(publicKey: String, secretKey: String)
    suspend fun updateRequestBatteryOptimizationTimestamp(timestamp: Long)

    suspend fun initializePreferences()
    suspend fun isInitialized(): Boolean
}


