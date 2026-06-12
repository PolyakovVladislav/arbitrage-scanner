package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import dev.poliakov.arbitrage.app.domain.useCases.FetchAllExchangesUseCase
import dev.poliakov.arbitrage.app.domain.useCases.FetchAllPricesUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldFundingHistoryDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldFundingsDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldLimitsDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.fundingHistory.FetchFundingsHistoryUseCase
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Desktop implementation of BackgroundWorkFetchScheduler based on coroutines.
 * This mirrors WorkManager behavior with periodic and one-shot jobs.
 */
class BackgroundWorkFetchSchedulerDesktopImpl(
    private val scope: CoroutineScope,
    private val fetchFundingsHistoryUseCase: FetchFundingsHistoryUseCase,
    private val fetchAllExchangesUseCase: FetchAllExchangesUseCase,
    private val fetchAllPricesUseCase: FetchAllPricesUseCase,
    private val cleanOldFundingHistoryDataUseCase: CleanOldFundingHistoryDataUseCase,
    private val cleanOldFundingsDataUseCase: CleanOldFundingsDataUseCase,
    private val cleanOldLimitsDataUseCase: CleanOldLimitsDataUseCase
) : BackgroundWorkFetchScheduler {

    private val tag = "BackgroundWorkFetchSchedulerDesktop"
    private val periodicJobs = mutableMapOf<String, Job>()
    private val oneShotJobs = mutableMapOf<String, Job>()

    private val fundingHistorySyncTag = "funding_histories_sync"
    private val fundingSyncTag = "funding_sync"
    private val priceFetchAndAlarmTag = "price_fetch_and_alarm"
    private val cleanupTag = "cleanup"

    override fun scheduleBackgroundFundingHistorySync() {
        schedulePeriodic(
            jobTag = fundingHistorySyncTag,
            intervalMs = 60 * 60 * 1000L
        ) {
            fetchFundingsHistoryUseCase()
        }
    }

    override fun cancelBackgroundFundingHistorySync() {
        cancelPeriodic(fundingHistorySyncTag)
    }

    override fun scheduleBackgroundFundingSync() {
        schedulePeriodic(
            jobTag = fundingSyncTag,
            intervalMs = 15 * 60 * 1000L
        ) {
            fetchAllExchangesUseCase()
        }
    }

    override fun cancelBackgroundFundingSync() {
        cancelPeriodic(fundingSyncTag)
    }

    override fun schedulePriceFetchAndAlarmsCheck() {
        scheduleOneShot(priceFetchAndAlarmTag) {
            fetchAllPricesUseCase()
        }
    }

    override fun cancelPriceFetchAndAlarmsCheck() {
        cancelOneShot(priceFetchAndAlarmTag)
    }

    override fun scheduleDataCleanup() {
        scheduleOneShot(cleanupTag) {
            cleanOldFundingHistoryDataUseCase()
            cleanOldFundingsDataUseCase()
            cleanOldLimitsDataUseCase()
        }
    }

    override fun cancelDataCleanup() {
        cancelOneShot(cleanupTag)
    }

    private fun schedulePeriodic(
        jobTag: String,
        intervalMs: Long,
        action: suspend () -> Unit
    ) {
        cancelPeriodic(jobTag)
        periodicJobs[jobTag] = scope.launch {
            logDebug(tag) { "Scheduled periodic job: $jobTag" }
            while (isActive) {
                runSafely(jobTag, action)
                delay(intervalMs)
            }
        }
    }

    private fun scheduleOneShot(
        jobTag: String,
        action: suspend () -> Unit
    ) {
        cancelOneShot(jobTag)
        oneShotJobs[jobTag] = scope.launch {
            logDebug(tag) { "Scheduled one-shot job: $jobTag" }
            runSafely(jobTag, action)
        }
    }

    private fun cancelPeriodic(jobTag: String) {
        periodicJobs.remove(jobTag)?.cancel()
        logDebug(tag) { "Cancelled periodic job: $jobTag" }
    }

    private fun cancelOneShot(jobTag: String) {
        oneShotJobs.remove(jobTag)?.cancel()
        logDebug(tag) { "Cancelled one-shot job: $jobTag" }
    }

    private suspend fun runSafely(
        jobTag: String,
        action: suspend () -> Unit
    ) {
        try {
            action()
            logDebug(tag) { "Job finished: $jobTag" }
        } catch (e: Throwable) {
            logError(tag, "Job failed: $jobTag", e)
        }
    }
}
