package dev.poliakov.arbitrage.app.data.repositoryImpl

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.poliakov.arbitrage.app.data.worker.DataCleanupWorker
import dev.poliakov.arbitrage.app.data.worker.FundingAndLimitsFetchWorker
import dev.poliakov.arbitrage.app.data.worker.FundingHistoryFetchWorker
import dev.poliakov.arbitrage.app.data.worker.PriceFetchAndAlarmsCheckWorker
import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

class BackgroundWorkFetchSchedulerImpl(
    private val context: Context
) : BackgroundWorkFetchScheduler {

    private val fundingHistorySyncTag = "funding_histories_sync"
    private val fundingSyncTag = "funding_sync"
    private val priceFetchAndAlarmTag = "price_fetch_and_alarm"
    private val cleanupTag = "cleanup"

    override fun scheduleBackgroundFundingHistorySync() {
        val request = PeriodicWorkRequestBuilder<FundingHistoryFetchWorker>(
            1,
            TimeUnit.HOURS
        )
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                5.minutes.toJavaDuration()
            )
            .addTag(fundingHistorySyncTag)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                fundingHistorySyncTag,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
    }

    override fun cancelBackgroundFundingHistorySync() {
        WorkManager.getInstance(context)
            .cancelUniqueWork(fundingHistorySyncTag)
    }

    override fun scheduleBackgroundFundingSync() {
        val request = PeriodicWorkRequestBuilder<FundingAndLimitsFetchWorker>(
            15,
            TimeUnit.MINUTES
        )
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                15.minutes.toJavaDuration()
            )
            .addTag(fundingSyncTag)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(fundingSyncTag, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    override fun cancelBackgroundFundingSync() {
        WorkManager.getInstance(context)
            .cancelUniqueWork(fundingHistorySyncTag)
    }

    override fun schedulePriceFetchAndAlarmsCheck() {
        val request = OneTimeWorkRequestBuilder<PriceFetchAndAlarmsCheckWorker>()
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                1.minutes.toJavaDuration()
            )
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag(priceFetchAndAlarmTag)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(priceFetchAndAlarmTag, ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancelPriceFetchAndAlarmsCheck() {
        WorkManager.getInstance(context)
            .cancelUniqueWork(priceFetchAndAlarmTag)
    }

    override fun scheduleDataCleanup() {
        val request = OneTimeWorkRequestBuilder<DataCleanupWorker>()
            .addTag(cleanupTag)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresCharging(true)
                    .setRequiresDeviceIdle(true)
                    .build()
            )
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(cleanupTag, ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancelDataCleanup() {
        WorkManager.getInstance(context)
            .cancelUniqueWork(cleanupTag)
    }
}
