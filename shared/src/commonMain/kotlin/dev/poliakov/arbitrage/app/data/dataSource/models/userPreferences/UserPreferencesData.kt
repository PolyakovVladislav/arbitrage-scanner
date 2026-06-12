package dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences

data class UserPreferencesData(
    val backgroundDataFetching: Boolean,
    val marketDataFetchFrequency: Long,
    val fundingDataFetchFrequency: Long,
    val lastMarketDataFetch: Long,
    val lastFundingDataFetch: Long,
    val filterMathConditions: FilterMathConditionsData,
    val lastBackgroundOptimizationRequestTimestamp: Long,
    val bingxApiPublicKey: String,
    val bingxApiSecretKey: String
)