package dev.poliakov.arbitrage.service

import android.app.ForegroundServiceStartNotAllowedException
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import dev.poliakov.arbitrage.app.domain.AlarmsRepository
import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import dev.poliakov.arbitrage.app.domain.useCases.FetchAllExchangesUseCase
import dev.poliakov.arbitrage.app.domain.useCases.FetchAllPricesUseCase
import dev.poliakov.arbitrage.extensions.currentLocalDateTime
import dev.poliakov.arbitrage.extensions.plusDuration
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.notificationsApi.api.AppNotification
import dev.poliakov.arbitrage.scheduler.SchedulerApi
import dev.poliakov.ui.service.ServiceCannotBecomeForegroundException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import kotlin.time.Duration

class ArbitrageService : LifecycleService() {
    companion object {

        private var service: ArbitrageService? = null

        fun startService(context: Context) {
            if (service == null) {
                val intent = Intent(context, ArbitrageService::class.java)
                context.startForegroundService(intent)
            }
        }
    }

    private val tag = "ArbitrageService"

    private val wakelockTag = "dev.poliakov.dualbot:LOCK"
    private val wakeLock by lazy {
        (baseContext.getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(1, wakelockTag)
    }

    private var dataFetchingJob: Job? = null
    private var alarmCollectorJob: Job? = null
    private var userPreferencesFlowCollectorJob: Job? = null

    private val appNotification: AppNotification by inject()
    private val fetchAllExchangesUseCase: FetchAllExchangesUseCase by inject()
    private val fetchAllPricesUseCase: FetchAllPricesUseCase by inject()
    private val alarmsRepository: AlarmsRepository by inject()
    private val userPreferencesRepository: UserPreferencesRepository by inject()
    private val backgroundWorkSchedulerApi: BackgroundWorkFetchScheduler by inject()
    private val scheduler: SchedulerApi by inject()

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return ArbitrageServiceBinder(this)
    }

    override fun onCreate() {
        logDebug(tag) { "onCreate" }
        service = this
        super.onCreate()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        super.onStartCommand(intent, flags, startId)
        logDebug(tag) { "OnStartCommand: $intent" }
        startForeground()

        userPreferencesFlowCollectorJob?.cancel()
        userPreferencesFlowCollectorJob = lifecycleScope.launch {
            userPreferencesRepository.userPreferencesFlow
                .map { it.backgroundDataFetching }
                .distinctUntilChanged()
                .collect { userPreferences ->
                    checkBackgroundDataFetchingAndRunFetching(
                        userPreferences
                    )
                }
        }

        alarmCollectorJob?.cancel()
//        alarmCollectorJob =
//            lifecycleScope.launch(Dispatchers.Default) { runExchangeRatesNotifier() }
        return START_STICKY
    }

    override fun onDestroy() {
        logDebug(tag) { "OnDestroy" }
        service = null
        stopForeground()
        super.onDestroy()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        super.onTimeout(startId, fgsType)
        logDebug(tag) { "onTimeout" }
        lifecycleScope.launch {
            val userPreferences = userPreferencesRepository.userPreferencesFlow.first()
            val priceFetchFrequency = userPreferences.marketDataFetchFrequency
            val fundingFetchFrequency = userPreferences.fundingDataFetchFrequency

            val nextFetchTime = currentLocalDateTime.plusDuration(
                if (priceFetchFrequency.inWholeMilliseconds < fundingFetchFrequency.inWholeMilliseconds) {
                    priceFetchFrequency
                } else {
                    fundingFetchFrequency
                }
            )
            scheduler.schedule(
                applicationContext,
                nextFetchTime,
                Duration.ZERO,
            )
            backgroundWorkSchedulerApi.schedulePriceFetchAndAlarmsCheck()
            stopForeground()
            stopSelf()
        }
    }

    private fun stopForeground() {
        logDebug(tag) { "stopForeground" }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    private fun startForeground() {
        logDebug(tag) { "startForeground" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                startForeground(
                    AppNotification.SERVICE_NOTIFICATION_ID,
                    appNotification.getServiceNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } catch (e: ForegroundServiceStartNotAllowedException) {
                logError(tag, e)
            } catch (e: ForegroundServiceStartNotAllowedException) {
                lifecycleScope.launch {
                    val userPreferences = userPreferencesRepository.userPreferencesFlow.first()
                    val priceFetchFrequency = userPreferences.marketDataFetchFrequency
                    val fundingFetchFrequency = userPreferences.fundingDataFetchFrequency

                    val nextFetchTime = currentLocalDateTime.plusDuration(
                        if (priceFetchFrequency.inWholeMilliseconds < fundingFetchFrequency.inWholeMilliseconds) {
                            priceFetchFrequency
                        } else {
                            fundingFetchFrequency
                        }
                    )
                    scheduler.schedule(
                        applicationContext,
                        nextFetchTime,
                        Duration.ZERO,
                    )
                    backgroundWorkSchedulerApi.schedulePriceFetchAndAlarmsCheck()
                    stopForeground()
                    stopSelf()
                }
            }
        } else {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        AppNotification.SERVICE_NOTIFICATION_ID,
                        appNotification.getServiceNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                    )
                } else {
                    startForeground(
                        AppNotification.SERVICE_NOTIFICATION_ID,
                        appNotification.getServiceNotification(),
                    )
                }
            } catch (e: ServiceCannotBecomeForegroundException) {
                logError(tag, e)
            }
        }
    }

    private fun checkBackgroundDataFetchingAndRunFetching(isBackgroundDataFetchingEnabled: Boolean) {
        if (isBackgroundDataFetchingEnabled) {
            startForeground()
            if (dataFetchingJob?.isActive == false || dataFetchingJob == null) {
                dataFetchingJob = runArbitrageFetching()
                dataFetchingJob?.invokeOnCompletion { cause ->
                    logDebug(tag) { "Arbitrage job completed. Cause = $cause" }
                }
            }
        } else {
            scheduler.cancelSchedule(applicationContext)
            dataFetchingJob?.cancel()
            stopForeground()
            stopSelf()
        }
    }

    private fun runArbitrageFetching(): Job {
        return lifecycleScope.launch {
            wakeLock()

            val userPreferences = userPreferencesRepository.userPreferencesFlow.first()
            val lastMarketDataFetch = userPreferences.lastMarketDataFetch
            val lastFundingDataFetch = userPreferences.lastFundingDataFetch
            val priceFetchFrequency = userPreferences.marketDataFetchFrequency
            val fundingFetchFrequency = userPreferences.fundingDataFetchFrequency

            val isMarketDataFetchingRequired =
                lastMarketDataFetch.plusDuration(priceFetchFrequency) <= currentLocalDateTime
            val isFundingDataFetchingRequired =
                lastFundingDataFetch.plusDuration(fundingFetchFrequency) <= currentLocalDateTime

            val nextFetchTime = currentLocalDateTime.plusDuration(
                if (priceFetchFrequency.inWholeMilliseconds < fundingFetchFrequency.inWholeMilliseconds) {
                    priceFetchFrequency
                } else {
                    fundingFetchFrequency
                }
            )
            scheduler.schedule(
                applicationContext,
                nextFetchTime,
                Duration.ZERO,
            )
            logDebug(tag) { "Fetch scheduled: $nextFetchTime" }

            if (isFundingDataFetchingRequired) {
                userPreferencesRepository.updateLastMarketDataFetch(currentLocalDateTime)
                fetchAllExchangesUseCase()
                userPreferencesRepository.updateLastMarketDataFetch(currentLocalDateTime)
                userPreferencesRepository.updateLastFundingDataFetch(currentLocalDateTime)
            } else if (isMarketDataFetchingRequired) {
                fetchAllPricesUseCase()
                userPreferencesRepository.updateLastMarketDataFetch(currentLocalDateTime)
            }
            releaseWakeLock()
        }
    }

    @OptIn(FlowPreview::class)
//    private suspend fun runExchangeRatesNotifier() {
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
//                    .filter { alarm -> (alarm.tokens is TokenAlarmCondition.Any || (alarm.tokens is TokenAlarmCondition.Tokens && alarm.tokens.list.isNotEmpty())) }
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
//                                    alarm.tokens.excluded.contains(exchangePairResult.getOrNull()?.tokenName)
//                                        .not()
//                                } else {
//                                    (alarm.tokens as TokenAlarmCondition.Tokens).list.contains(
//                                        exchangePair?.tokenName
//                                    )
//                                }
//                            }
//                            .forEach { exchangePairResult ->
//                                val exchangePair = exchangePairResult.getOrNull()!!
//                                val fundingConditionBoolean =
//                                    if (alarm.fundingSpreadConditionEnabled) {
//                                        if (exchangePair.fundingFeeSpread.isException || exchangePair.fundingFeeSpread.getOrNull() == null) {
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
//                                            val message = baseContext.getString(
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
//                                                val message = baseContext.getString(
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
//                                                val message = baseContext.getString(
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
//                                                val message = baseContext.getString(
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

    private fun wakeLock(timeout: Long = 7 * 60 * 1000L) {
        try {
            wakeLock.acquire(timeout)
            logDebug(tag) { "wakeLock acquired" }
        } catch (ex: Exception) {
            logError(tag, ex)
        }
    }

    private fun releaseWakeLock() {
        try {
            logDebug(tag) { "wakeLock released" }
            wakeLock.release()
        } catch (ex: Exception) {
            logError(tag, ex)
        }
    }
}
