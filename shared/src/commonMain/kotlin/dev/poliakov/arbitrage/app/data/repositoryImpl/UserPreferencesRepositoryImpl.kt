package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.UserPreferencesDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.FilterMathConditionsData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.LogicalConditionData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.MathConditionAndValueData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.MathConditionData
import dev.poliakov.arbitrage.app.data.dataSource.models.userPreferences.UserPreferencesData
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import dev.poliakov.arbitrage.app.domain.models.alarms.MathCondition
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.userPreferences.FilterMathConditions
import dev.poliakov.arbitrage.app.domain.models.userPreferences.LogicalCondition
import dev.poliakov.arbitrage.app.domain.models.userPreferences.MathConditionAndValue
import dev.poliakov.arbitrage.app.domain.models.userPreferences.UserPreferences
import dev.poliakov.arbitrage.extensions.toEpochMilliseconds
import dev.poliakov.arbitrage.extensions.toLocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class UserPreferencesRepositoryImpl(
    private val dataSource: UserPreferencesDataSource
) : UserPreferencesRepository {

    override val userPreferencesFlow: Flow<UserPreferences>
        get() = dataSource
            .userPreferencesFlow
            .flowOn(Dispatchers.Default)
            .map { it.toDomain() }

    override suspend fun insertUserPreferences(userPreferences: UserPreferences) {
        withContext(Dispatchers.Default) {
            dataSource.insertUserPreferences(userPreferences.toData())
        }
    }

    override suspend fun updateBackgroundDataFetching(value: Boolean) {
        withContext(Dispatchers.Default) {
            dataSource.updateBackgroundDataFetching(value)
        }
    }

    override suspend fun updateMarketDataFetchFrequency(value: Duration) {
        withContext(Dispatchers.Default) {
            dataSource.updateMarketDataFetchFrequency(value.inWholeMilliseconds)
        }
    }

    override suspend fun updateFundingDataFetchFrequency(value: Duration) {
        withContext(Dispatchers.Default) {
            dataSource.updateFundingDataFetchFrequency(value.inWholeMilliseconds)
        }
    }

    override suspend fun updateLastMarketDataFetch(timestamp: LocalDateTime) {
        withContext(Dispatchers.Default) {
            dataSource.updateLastMarketDataFetch(timestamp.toEpochMilliseconds())
        }
    }

    override suspend fun updateLastFundingDataFetch(timestamp: LocalDateTime) {
        withContext(Dispatchers.Default) {
            dataSource.updateLastFundingDataFetch(timestamp.toEpochMilliseconds())
        }
    }

    override suspend fun updateFilterConditions(filterMathConditions: FilterMathConditions) {
        withContext(Dispatchers.Default) {
            dataSource.updateFilterMathConditions(filterMathConditions.toData())
        }
    }

    override suspend fun updateBingxApiCredentials(publicKey: String, secretKey: String) {
        withContext(Dispatchers.Default) {
            dataSource.updateBingxApiCredentials(publicKey.trim(), secretKey.trim())
        }
    }

    override suspend fun updateRequestBatteryOptimizationTimestamp(timestamp: Long) {
        withContext(Dispatchers.Default) {
            dataSource.updateRequestBatteryOptimizationTimestamp(timestamp)
        }
    }

    override suspend fun initializeUserPreferences() {
        dataSource.initializePreferences()
    }

    override suspend fun isInitialized(): Boolean {
        return dataSource.isInitialized()
    }

    private fun UserPreferencesData.toDomain(): UserPreferences {
        fun FilterMathConditionsData.toDomain(): FilterMathConditions {
            fun MathConditionAndValueData.toDomain(): MathConditionAndValue =
                MathConditionAndValue(
                    isEnabled = isEnabled,
                    mathCondition = when (mathCondition) {
                        MathConditionData.GREATER_THAN -> MathCondition.GREATER_THAN
                        MathConditionData.LESS_THAN -> MathCondition.LESS_THAN
                    },
                    value = value
                )

            fun List<ExchangeNameData>.toDomain(): List<ExchangeName> =
                map { ExchangeName.valueOf(it.name) }

            return FilterMathConditions(
                enabledExchanges = enabledExchanges.toDomain(),
                fundingAndSpreadLogicalCondition = LogicalCondition.valueOf(
                    fundingAndSpreadLogicalCondition.name
                ),
                fundingSpreadCondition = fundingSpreadCondition.toDomain(),
                spreadCondition = spreadCondition.toDomain(),
                amountTrade24hCondition = amountTrade24hCondition.toDomain(),
                limitsCondition = limitsCondition.toDomain(),
                fundingSum1Day = fundingSum1Day.toDomain(),
                fundingSum2Days = fundingSum2Days.toDomain(),
                fundingSum3Days = fundingSum3Days.toDomain(),
                fundingSum7Days = fundingSum7Days.toDomain(),
                fundingSum14Days = fundingSum14Days.toDomain()
            )
        }

        return UserPreferences(
            backgroundDataFetching = backgroundDataFetching,
            marketDataFetchFrequency = marketDataFetchFrequency.milliseconds,
            fundingDataFetchFrequency = fundingDataFetchFrequency.milliseconds,
            lastMarketDataFetch = lastMarketDataFetch.toLocalDateTime(),
            lastFundingDataFetch = lastFundingDataFetch.toLocalDateTime(),
            filterMathConditions = filterMathConditions.toDomain(),
            lastBackgroundOptimizationRequestTimestamp = lastBackgroundOptimizationRequestTimestamp,
            bingxApiPublicKey = bingxApiPublicKey,
            bingxApiSecretKey = bingxApiSecretKey
        )
    }

    private fun UserPreferences.toData(): UserPreferencesData {
        return UserPreferencesData(
            backgroundDataFetching = backgroundDataFetching,
            marketDataFetchFrequency = marketDataFetchFrequency.inWholeMilliseconds,
            fundingDataFetchFrequency = fundingDataFetchFrequency.inWholeMilliseconds,
            lastMarketDataFetch = lastMarketDataFetch.toEpochMilliseconds(),
            lastFundingDataFetch = lastFundingDataFetch.toEpochMilliseconds(),
            filterMathConditions = filterMathConditions.toData(),
            lastBackgroundOptimizationRequestTimestamp = lastBackgroundOptimizationRequestTimestamp,
            bingxApiPublicKey = bingxApiPublicKey,
            bingxApiSecretKey = bingxApiSecretKey
        )
    }

    private fun FilterMathConditions.toData(): FilterMathConditionsData {
        fun MathConditionAndValue.toData(): MathConditionAndValueData =
            MathConditionAndValueData(
                isEnabled = isEnabled,
                mathCondition = when (mathCondition) {
                    MathCondition.GREATER_THAN -> MathConditionData.GREATER_THAN
                    MathCondition.LESS_THAN -> MathConditionData.LESS_THAN
                },
                value = value
            )

        fun List<ExchangeName>.toData(): List<ExchangeNameData> =
            map { ExchangeNameData.valueOf(it.name) }

        return FilterMathConditionsData(
            enabledExchanges = enabledExchanges.toData(),
            fundingAndSpreadLogicalCondition = LogicalConditionData.valueOf(
                fundingAndSpreadLogicalCondition.name
            ),
            fundingSpreadCondition = fundingSpreadCondition.toData(),
            spreadCondition = spreadCondition.toData(),
            amountTrade24hCondition = amountTrade24hCondition.toData(),
            limitsCondition = limitsCondition.toData(),
            fundingSum1Day = fundingSum1Day.toData(),
            fundingSum2Days = fundingSum2Days.toData(),
            fundingSum3Days = fundingSum3Days.toData(),
            fundingSum7Days = fundingSum7Days.toData(),
            fundingSum14Days = fundingSum14Days.toData()
        )
    }
}