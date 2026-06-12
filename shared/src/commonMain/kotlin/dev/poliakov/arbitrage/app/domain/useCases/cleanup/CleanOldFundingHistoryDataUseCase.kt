package dev.poliakov.arbitrage.app.domain.useCases.cleanup

import dev.poliakov.arbitrage.app.domain.CacheRepository
import dev.poliakov.arbitrage.app.domain.models.exchange.Period

class CleanOldFundingHistoryDataUseCase(
    private val cacheRepository: CacheRepository
) {

    private val tag = "CleanOldFundingHistoryDataUseCase"

    suspend operator fun invoke() {
        cacheRepository.cleanOldFundingHistoryData(Period.TWO_WEEKS.timeMillis)
    }
}