package dev.poliakov.arbitrage.app.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.useCases.fundingHistory.FetchFundingsHistoryUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class FundingHistoryFetchWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val fetchFundingsHistoryUseCase: FetchFundingsHistoryUseCase by inject()

    override suspend fun doWork(): Result {
        val result = fetchFundingsHistoryUseCase()
        return if (result is DataResult.Success || result is DataResult.Loading) {
            Result.success()
        } else {
            Result.failure()
        }
    }
}