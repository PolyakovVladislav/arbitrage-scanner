package dev.poliakov.arbitrage.app.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.poliakov.arbitrage.app.domain.useCases.FetchAllExchangesUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class FundingAndLimitsFetchWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val fetchAllExchangesUseCase: FetchAllExchangesUseCase by inject()

    override suspend fun doWork(): Result {
        return try {
            fetchAllExchangesUseCase()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}