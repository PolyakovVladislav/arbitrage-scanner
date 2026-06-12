package dev.poliakov.arbitrage.app.domain.useCases.cleanup

import dev.poliakov.arbitrage.app.domain.LBankRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CleanOldLimitsDataUseCase(
    private val lBankRepository: LBankRepository
) {

    suspend operator fun invoke() {
        withContext(Dispatchers.Default) {
            lBankRepository.cleanOldLimitsData(86_400_000) //24h
        }
    }
}