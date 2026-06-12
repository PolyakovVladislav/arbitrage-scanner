package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FetchAllPricesUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository
) {

    private val tag = "FetchAllPricesUseCase"

    suspend operator fun invoke() {
        if (ExchangeName.entries.size > 7) throw Exception("New exchange not added")
        withContext(Dispatchers.Default) {
            coroutineScope {
                launch {
                    mexcRepository.fetchPricesAndFundings()
                }
                launch {
                    lBankRepository.fetchPricesAndFundings()
                }
                launch {
                    gateRepository.fetchExchange()
                }
                launch {
                    binanceRepository.fetchFutures(360_000, 360_000)
                }
                launch {
                    bingxRepository.fetchFutures()
                }
                launch {
                    asterRepository.fetchFutures()
                }
                launch {
                    okxRepository.fetchFutures()
                }
            }
        }
    }
}