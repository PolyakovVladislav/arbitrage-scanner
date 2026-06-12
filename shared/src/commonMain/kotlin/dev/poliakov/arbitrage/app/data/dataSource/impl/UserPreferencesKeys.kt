package dev.poliakov.arbitrage.app.data.dataSource.impl

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

internal object UserPreferencesKeys {
    val backgroundDataFetching = booleanPreferencesKey("backgroundDataFetching")
    val marketDataFetchFrequency = longPreferencesKey("marketDataFetchFrequency")
    val fundingDataFetchFrequency = longPreferencesKey("fundingDataFetchFrequency")
    val lastMarketDataFetch = longPreferencesKey("lastMarketDataFetch")
    val lastFundingDataFetch = longPreferencesKey("lastFundingDataFetch")
    val filterMathConditions = stringPreferencesKey("filterMathConditions")
    val isUserPreferencesInitialized = booleanPreferencesKey("isUserPreferencesInitialized")
    val lastBackgroundOptimizationRequestTimestamp =
        longPreferencesKey("lastBackgroundOptimizationRequestTimestamp")
    val bingxApiPublicKey = stringPreferencesKey("bingxApiPublicKey")
    val bingxApiSecretKey = stringPreferencesKey("bingxApiSecretKey")
}
