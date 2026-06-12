package dev.poliakov.arbitrage.app.domain.useCases.cleanup

import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CleanOldFundingsDataUseCase(
    private val mexcRepository: MexcRepository,
    private val okxRepository: OkxRepository,
) {

    suspend operator fun invoke() {
        withContext(Dispatchers.Default) {
            mexcRepository.cleanOldFundingData(86_400_000) //24h
            okxRepository.cleanOldFundingData(86_400_000) //24h
        }
    }
}