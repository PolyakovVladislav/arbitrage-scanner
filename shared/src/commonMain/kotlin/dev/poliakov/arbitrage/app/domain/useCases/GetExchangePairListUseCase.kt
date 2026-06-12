package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.combineAllExchangePairs
import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangePairsSnapshot
import kotlinx.coroutines.flow.first

class GetExchangePairListUseCase(
    private val lBankRepository: LBankRepository,
    private val mexcRepository: MexcRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository
) {

    private val tag = "GetExchangePairListUseCase"

    suspend operator fun invoke(): ExchangePairsSnapshot {
        return combineAllExchangePairs(
            lBankRepository.exchangeFlow.first(),
            mexcRepository.exchangeFlow.first(),
            gateRepository.exchangeFlow.first(),
            binanceRepository.exchangeFlow.first(),
            bingxRepository.exchangeFlow.first(),
            asterRepository.exchangeFlow.first(),
            okxRepository.exchangeFlow.first()
        )
    }
}
