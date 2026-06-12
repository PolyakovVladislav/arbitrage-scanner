package dev.poliakov.arbitrage.app.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.poliakov.arbitrage.app.domain.AlarmsRepository
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import dev.poliakov.arbitrage.extensions.currentLocalDateTime
import dev.poliakov.arbitrage.extensions.plusDuration
import dev.poliakov.arbitrage.notificationsApi.api.AppNotification
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PriceFetchAndAlarmsCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val userPreferencesRepository: UserPreferencesRepository by inject()
    private val alarmsRepository: AlarmsRepository by inject()
    private val appNotification: AppNotification by inject()

    override suspend fun doWork(): Result {
        return try {
            val userPreferences = userPreferencesRepository.userPreferencesFlow.first()
            val lastMarketDataFetch = userPreferences.lastMarketDataFetch
            val lastFundingDataFetch = userPreferences.lastFundingDataFetch
            val priceFetchFrequency = userPreferences.marketDataFetchFrequency
            val fundingFetchFrequency = userPreferences.fundingDataFetchFrequency

            lastMarketDataFetch.plusDuration(priceFetchFrequency) <= currentLocalDateTime
            lastFundingDataFetch.plusDuration(fundingFetchFrequency) <= currentLocalDateTime

            coroutineScope {
//                collectorJob = launch { runExchangeRatesNotifier(applicationContext) }

//                if (isFundingDataFetchingRequired) {
//                    userPreferencesRepository.updateLastMarketDataFetch(currentLocalDateTime)
//
//                    exchangeDataRepository.fetchPrices()
//                    collectorJob?.cancel()
//                    userPreferencesRepository.updateLastMarketDataFetch(currentLocalDateTime)
//                    userPreferencesRepository.updateLastFundingDataFetch(currentLocalDateTime)
//                } else if (isMarketDataFetchingRequired) {
//
//                    exchangeDataRepository.fetchPrices()
//                    collectorJob?.cancel()
//                    userPreferencesRepository.updateLastMarketDataFetch(currentLocalDateTime)
//                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

//    private suspend fun runExchangeRatesNotifier(context: Context) {
//        combine(
//            exchangeDataRepository.exchangeRatesFlow,
//            alarmsRepository.alarmsFlow
//        ) { exchangePairs, alarms ->
//            Pair(exchangePairs, alarms)
//        }.flowOn(Dispatchers.Default)
//            .sample(15000)
//            .collect {
//                val exchangePairs = it.first.getOrNull()
//                if (exchangePairs.isNullOrEmpty()) {
//                    return@collect
//                }
//                val alarms = it.second
//                alarms
//                    .filter { alarm -> alarm.isEnabled }
//                    .filter { alarm -> alarm.tokens is TokenAlarmCondition.Any || (alarm.tokens is TokenAlarmCondition.Tokens && alarm.tokens.list.isNotEmpty()) }
//                    .filter { alarm -> alarm.exchanges.isNotEmpty() }
//                    .filter { alarm -> alarm.spreadConditionEnabled || alarm.fundingSpreadConditionEnabled }
//                    .forEach { alarm ->
//                        exchangePairs
//                            .filterNot { exchangePairResult ->
//                                exchangePairResult.isException || exchangePairResult.getOrNull() == null
//                            }
//                            .filter { exchangePairResult ->
//                                val exchangePair = exchangePairResult.getOrNull()
//                                alarm.exchanges.contains(exchangePair?.exchangeOne?.exchangeName) && alarm.exchanges.contains(
//                                    exchangePair?.exchangeTwo?.exchangeName
//                                )
//                            }
//                            .filter { exchangePairResult ->
//                                val exchangePair = exchangePairResult.getOrNull()
//                                if (alarm.tokens is TokenAlarmCondition.Any) {
//                                    alarm.tokens.excluded.contains(exchangePairResult.getOrNull()?.tokenName).not()
//                                } else {
//                                    (alarm.tokens as TokenAlarmCondition.Tokens).list.contains(exchangePair?.tokenName)
//                                }
//                            }
//                            .forEach { exchangePairResult ->
//                                val exchangePair = exchangePairResult.getOrNull()!!
//                                val fundingConditionBoolean =
//                                    if (alarm.fundingSpreadConditionEnabled) {
//                                        if (exchangePairResult.isException || exchangePairResult.getOrNull() == null || exchangePairResult.getOrNull()?.fundingFeeSpread?.isLoading == true) {
//                                            false
//                                        } else {
//                                            when (alarm.fundingSpreadMathCondition) {
//                                                MathCondition.GREATER_THAN -> exchangePair.fundingFeeSpread.getOrNull()!! >= alarm.fundingSpreadConditionValue
//                                                MathCondition.LESS_THAN -> exchangePair.fundingFeeSpread.getOrNull()!! < alarm.fundingSpreadConditionValue
//                                            }
//                                        }
//                                    } else {
//                                        false
//                                    }
//                                val spreadConditionBoolean = if (alarm.spreadConditionEnabled) {
//                                    when (alarm.spreadMathCondition) {
//                                        MathCondition.GREATER_THAN -> exchangePair.spread >= alarm.spreadConditionValue
//                                        MathCondition.LESS_THAN -> exchangePair.spread <= alarm.spreadConditionValue
//                                    }
//                                } else {
//                                    false
//                                }
//
//                                var shortExchangeName = ""
//                                var longExchangeName = ""
//                                when (exchangePair.exchangeOnePositionType) {
//                                    PositionType.Long -> longExchangeName =
//                                        exchangePair.exchangeOne.exchangeName.name
//
//                                    PositionType.Short -> shortExchangeName =
//                                        exchangePair.exchangeOne.exchangeName.name
//                                }
//                                when (exchangePair.exchangeTwoPositionType) {
//                                    PositionType.Long -> longExchangeName =
//                                        exchangePair.exchangeTwo.exchangeName.name
//
//                                    PositionType.Short -> shortExchangeName =
//                                        exchangePair.exchangeTwo.exchangeName.name
//                                }
//                                val title =
//                                    "${exchangePair.tokenName}: \uD83D\uDFE2$longExchangeName - \uD83D\uDD34$shortExchangeName"
//
//                                val priceFetchRate =
//                                    userPreferencesRepository.userPreferencesFlow.first().marketDataFetchFrequency.inWholeMilliseconds
//                                val alarmTriggeredRecords =
//                                    alarmsRepository
//                                        .alarmTriggeredRecordsFlow
//                                        .first()
//                                        .filter { alarmTriggeredRecord ->
//                                            alarmTriggeredRecord.alarmId == alarm.id &&
//                                                    alarmTriggeredRecord.timestamp + priceFetchRate > System.currentTimeMillis()
//                                        }
//                                val isNewNotification =
//                                    alarmTriggeredRecords
//                                        .none { alarmTriggeredRecord ->
//                                            alarmTriggeredRecord.token == exchangePair.tokenName &&
//                                                    alarmTriggeredRecord.exchangeOne == exchangePair.exchangeOne.exchangeName &&
//                                                    alarmTriggeredRecord.exchangeOnePositionType == exchangePair.exchangeOnePositionType &&
//                                                    alarmTriggeredRecord.exchangeTwo == exchangePair.exchangeTwo.exchangeName &&
//                                                    alarmTriggeredRecord.exchangeTwoPositionType == exchangePair.exchangeTwoPositionType
//                                        }
//                                when (alarm.fundingAndSpreadCondition) {
//                                    LogicalCondition.AND -> {
//                                        if (fundingConditionBoolean && spreadConditionBoolean && isNewNotification) {
//                                            val notificationId =
//                                                "$shortExchangeName|$longExchangeName|${exchangePair.tokenName}|A".hashCode()
//                                            val message = context.getString(
//                                                R.string.alarm_spread_and_funding_spread_triggered_message,
//                                                exchangePair.fundingFeeSpread.getOrNull()
//                                                    ?.roundTo(2)
//                                                    .toString(),
//                                                if (alarm.fundingSpreadMathCondition == MathCondition.GREATER_THAN) ">" else "<",
//                                                alarm.fundingSpreadConditionValue.toString(),
//                                                exchangePair.spread.roundTo(2).toString(),
//                                                if (alarm.spreadMathCondition == MathCondition.GREATER_THAN) ">" else "<",
//                                                alarm.spreadConditionValue.toString()
//                                            )
//                                            appNotification.showAlarmNotification(
//                                                title,
//                                                message,
//                                                notificationId
//                                            )
//                                            alarmsRepository.addAlarmTriggeredRecord(
//                                                alarm.id,
//                                                exchangePair.tokenName,
//                                                exchangePair.exchangeOne.exchangeName,
//                                                exchangePair.exchangeOnePositionType,
//                                                exchangePair.exchangeTwo.exchangeName,
//                                                exchangePair.exchangeTwoPositionType,
//                                                System.currentTimeMillis(),
//                                                exchangePair.fundingFeeSpread.getOrNull(),
//                                                exchangePair.spread
//                                            )
//                                        }
//                                    }
//
//                                    LogicalCondition.OR -> {
//                                        when {
//                                            fundingConditionBoolean && spreadConditionBoolean && isNewNotification -> {
//                                                val notificationId =
//                                                    "$shortExchangeName|$longExchangeName|${exchangePair.tokenName}|A".hashCode()
//                                                val message = context.getString(
//                                                    R.string.alarm_spread_and_funding_spread_triggered_message,
//                                                    exchangePair.fundingFeeSpread.getOrNull()
//                                                        ?.roundTo(2).toString(),
//                                                    if (alarm.fundingSpreadMathCondition == MathCondition.GREATER_THAN) ">" else "<",
//                                                    alarm.fundingSpreadConditionValue.toString(),
//                                                    exchangePair.spread.roundTo(2).toString(),
//                                                    if (alarm.spreadMathCondition == MathCondition.GREATER_THAN) ">" else "<",
//                                                    alarm.spreadConditionValue.toString()
//                                                )
//                                                appNotification.showAlarmNotification(
//                                                    title,
//                                                    message,
//                                                    notificationId
//                                                )
//                                                alarmsRepository.addAlarmTriggeredRecord(
//                                                    alarm.id,
//                                                    exchangePair.tokenName,
//                                                    exchangePair.exchangeOne.exchangeName,
//                                                    exchangePair.exchangeOnePositionType,
//                                                    exchangePair.exchangeTwo.exchangeName,
//                                                    exchangePair.exchangeTwoPositionType,
//                                                    System.currentTimeMillis(),
//                                                    exchangePair.fundingFeeSpread.getOrNull(),
//                                                    exchangePair.spread
//                                                )
//                                            }
//
//                                            fundingConditionBoolean && !spreadConditionBoolean && isNewNotification -> {
//                                                val notificationId =
//                                                    "$shortExchangeName|$longExchangeName|${exchangePair.tokenName}|B".hashCode()
//                                                val message = context.getString(
//                                                    R.string.alarm_funding_spread_triggered_message,
//                                                    exchangePair.fundingFeeSpread.getOrNull()
//                                                        ?.roundTo(2).toString(),
//                                                    if (alarm.fundingSpreadMathCondition == MathCondition.GREATER_THAN) ">" else "<",
//                                                    alarm.fundingSpreadConditionValue.toString(),
//                                                )
//                                                appNotification.showAlarmNotification(
//                                                    title,
//                                                    message,
//                                                    notificationId
//                                                )
//                                                alarmsRepository.addAlarmTriggeredRecord(
//                                                    alarm.id,
//                                                    exchangePair.tokenName,
//                                                    exchangePair.exchangeOne.exchangeName,
//                                                    exchangePair.exchangeOnePositionType,
//                                                    exchangePair.exchangeTwo.exchangeName,
//                                                    exchangePair.exchangeTwoPositionType,
//                                                    System.currentTimeMillis(),
//                                                    exchangePair.fundingFeeSpread.getOrNull(),
//                                                    exchangePair.spread
//                                                )
//                                            }
//
//                                            spreadConditionBoolean && !fundingConditionBoolean && isNewNotification -> {
//                                                val notificationId =
//                                                    "$shortExchangeName|$longExchangeName|${exchangePair.tokenName}|C".hashCode()
//                                                val message = context.getString(
//                                                    R.string.alarm_spread_triggered_message,
//                                                    exchangePair.spread.roundTo(2).toString(),
//                                                    if (alarm.spreadMathCondition == MathCondition.GREATER_THAN) ">" else "<",
//                                                    alarm.spreadConditionValue.toString()
//                                                )
//                                                appNotification.showAlarmNotification(
//                                                    title,
//                                                    message,
//                                                    notificationId
//                                                )
//                                                alarmsRepository.addAlarmTriggeredRecord(
//                                                    alarm.id,
//                                                    exchangePair.tokenName,
//                                                    exchangePair.exchangeOne.exchangeName,
//                                                    exchangePair.exchangeOnePositionType,
//                                                    exchangePair.exchangeTwo.exchangeName,
//                                                    exchangePair.exchangeTwoPositionType,
//                                                    System.currentTimeMillis(),
//                                                    exchangePair.fundingFeeSpread.getOrNull(),
//                                                    exchangePair.spread
//                                                )
//                                            }
//                                        }
//                                    }
//                                }
//                            }
//                    }
//            }
//    }
}