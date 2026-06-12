package dev.poliakov.arbitrage.app.data.dataSource.impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import dev.poliakov.arbitrage.app.data.dataSource.UserPreferencesDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.FilterMathConditionsData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.UserPreferencesData
import dev.poliakov.arbitrage.app.data.security.UserPreferencesCryptoService
import dev.poliakov.arbitrage.utils.fromJson
import dev.poliakov.arbitrage.utils.toJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class UserPreferencesDataSourceImpl(
    private val dataStore: DataStore<Preferences>,
    private val userPreferencesCryptoService: UserPreferencesCryptoService
) : UserPreferencesDataSource {

    override val userPreferencesFlow: Flow<UserPreferencesData>
        get() = dataStore.data
            .map { it.toData() }
            .flowOn(Dispatchers.Default)

    override suspend fun insertUserPreferences(userPreferencesData: UserPreferencesData) {
        dataStore.edit { prefs ->
            prefs[UserPreferencesKeys.backgroundDataFetching] =
                userPreferencesData.backgroundDataFetching
            prefs[UserPreferencesKeys.marketDataFetchFrequency] =
                userPreferencesData.marketDataFetchFrequency
            prefs[UserPreferencesKeys.fundingDataFetchFrequency] =
                userPreferencesData.fundingDataFetchFrequency
            prefs[UserPreferencesKeys.lastMarketDataFetch] = userPreferencesData.lastMarketDataFetch
            prefs[UserPreferencesKeys.lastFundingDataFetch] =
                userPreferencesData.lastFundingDataFetch
            prefs[UserPreferencesKeys.filterMathConditions] =
                userPreferencesData.filterMathConditions.toJson()
            prefs[UserPreferencesKeys.isUserPreferencesInitialized] = true
            prefs[UserPreferencesKeys.lastBackgroundOptimizationRequestTimestamp] =
                userPreferencesData.lastBackgroundOptimizationRequestTimestamp
            prefs[UserPreferencesKeys.bingxApiPublicKey] =
                userPreferencesCryptoService.encrypt(userPreferencesData.bingxApiPublicKey.trim())
            prefs[UserPreferencesKeys.bingxApiSecretKey] =
                userPreferencesCryptoService.encrypt(userPreferencesData.bingxApiSecretKey.trim())
        }
    }

    override suspend fun updateBackgroundDataFetching(value: Boolean) {
        dataStore.edit { it[UserPreferencesKeys.backgroundDataFetching] = value }
    }

    override suspend fun updateMarketDataFetchFrequency(value: Long) {
        dataStore.edit { it[UserPreferencesKeys.marketDataFetchFrequency] = value }
    }

    override suspend fun updateFundingDataFetchFrequency(value: Long) {
        dataStore.edit { it[UserPreferencesKeys.fundingDataFetchFrequency] = value }
    }

    override suspend fun updateLastMarketDataFetch(value: Long) {
        dataStore.edit { it[UserPreferencesKeys.lastMarketDataFetch] = value }
    }

    override suspend fun updateLastFundingDataFetch(value: Long) {
        dataStore.edit { it[UserPreferencesKeys.lastFundingDataFetch] = value }
    }

    override suspend fun initializePreferences() {
        dataStore.edit { prefs ->
            prefs[UserPreferencesKeys.backgroundDataFetching] = false
            prefs[UserPreferencesKeys.marketDataFetchFrequency] = 5 * 60 * 1000L
            prefs[UserPreferencesKeys.fundingDataFetchFrequency] = 15 * 60 * 1000L
            prefs[UserPreferencesKeys.lastMarketDataFetch] = 0L
            prefs[UserPreferencesKeys.lastFundingDataFetch] = 0L
            prefs[UserPreferencesKeys.filterMathConditions] = FilterMathConditionsData().toJson()
            prefs[UserPreferencesKeys.isUserPreferencesInitialized] = true
            prefs[UserPreferencesKeys.lastBackgroundOptimizationRequestTimestamp] = 0L
            prefs[UserPreferencesKeys.bingxApiPublicKey] = userPreferencesCryptoService.encrypt("")
            prefs[UserPreferencesKeys.bingxApiSecretKey] = userPreferencesCryptoService.encrypt("")
        }
    }

    override suspend fun updateFilterMathConditions(filterMathConditionsData: FilterMathConditionsData) {
        dataStore.edit {
            it[UserPreferencesKeys.filterMathConditions] = filterMathConditionsData.toJson()
        }
    }

    override suspend fun updateRequestBatteryOptimizationTimestamp(timestamp: Long) {
        dataStore.edit {
            it[UserPreferencesKeys.lastBackgroundOptimizationRequestTimestamp] = timestamp
        }
    }

    override suspend fun updateBingxApiCredentials(publicKey: String, secretKey: String) {
        dataStore.edit { prefs ->
            prefs[UserPreferencesKeys.bingxApiPublicKey] =
                userPreferencesCryptoService.encrypt(publicKey.trim())
            prefs[UserPreferencesKeys.bingxApiSecretKey] =
                userPreferencesCryptoService.encrypt(secretKey.trim())
        }
    }

    override suspend fun isInitialized(): Boolean {
        return dataStore.data.first()[UserPreferencesKeys.isUserPreferencesInitialized] ?: false
    }

    private fun Preferences.toData(): UserPreferencesData {
        return UserPreferencesData(
            backgroundDataFetching = this[UserPreferencesKeys.backgroundDataFetching] ?: false,
            marketDataFetchFrequency = this[UserPreferencesKeys.marketDataFetchFrequency]
                ?: (5 * 60 * 1000L),
            fundingDataFetchFrequency = this[UserPreferencesKeys.fundingDataFetchFrequency]
                ?: (15 * 60 * 1000L),
            lastMarketDataFetch = this[UserPreferencesKeys.lastMarketDataFetch] ?: 0,
            lastFundingDataFetch = this[UserPreferencesKeys.lastFundingDataFetch] ?: 0,
            filterMathConditions = this[UserPreferencesKeys.filterMathConditions]?.fromJson()
                ?: FilterMathConditionsData(),
            lastBackgroundOptimizationRequestTimestamp =
                this[UserPreferencesKeys.lastBackgroundOptimizationRequestTimestamp] ?: 0,
            bingxApiPublicKey = this[UserPreferencesKeys.bingxApiPublicKey]
                ?.let { userPreferencesCryptoService.decrypt(it) }
                ?: "",
            bingxApiSecretKey = this[UserPreferencesKeys.bingxApiSecretKey]
                ?.let { userPreferencesCryptoService.decrypt(it) }
                ?: ""
        )
    }
}
