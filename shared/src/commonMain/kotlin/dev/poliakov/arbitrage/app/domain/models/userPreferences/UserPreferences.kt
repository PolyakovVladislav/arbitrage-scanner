package dev.poliakov.arbitrage.app.domain.models.userPreferences

import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration

data class UserPreferences(
    val backgroundDataFetching: Boolean,
    val marketDataFetchFrequency: Duration,
    val fundingDataFetchFrequency: Duration,
    val lastMarketDataFetch: LocalDateTime,
    val lastFundingDataFetch: LocalDateTime,
    val filterMathConditions: FilterMathConditions,
    val lastBackgroundOptimizationRequestTimestamp: Long,
    val bingxApiPublicKey: String,
    val bingxApiSecretKey: String
)
