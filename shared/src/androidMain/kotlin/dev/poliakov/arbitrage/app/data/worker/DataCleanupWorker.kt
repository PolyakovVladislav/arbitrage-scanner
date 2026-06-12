package dev.poliakov.arbitrage.app.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldFundingHistoryDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldFundingsDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldLimitsDataUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class DataCleanupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val cleanOldFundingHistoryDataUseCase: CleanOldFundingHistoryDataUseCase by inject()
    private val cleanOldFundingsDataUseCase: CleanOldFundingsDataUseCase by inject()
    private val cleanOldLimitsDataUseCase: CleanOldLimitsDataUseCase by inject()

    override suspend fun doWork(): Result {
        try {
            cleanOldFundingHistoryDataUseCase()
            cleanOldFundingsDataUseCase()
            cleanOldLimitsDataUseCase()
        } catch (_: Throwable) {
            return Result.failure()
        }
        return Result.success()
    }
}