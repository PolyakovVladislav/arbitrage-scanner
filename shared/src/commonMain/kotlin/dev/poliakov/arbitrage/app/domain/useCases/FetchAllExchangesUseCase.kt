package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.PinnedExchangePairsRepository
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FetchAllExchangesUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository,
    private val pinnedRepository: PinnedExchangePairsRepository,
) {

    private val tag = "FetchAllExchangesUseCase"

    suspend operator fun invoke() {
        if (ExchangeName.entries.size > 7) throw Exception("New exchange not added")
        withContext(Dispatchers.Default) {
            coroutineScope {
                launch {
                    mexcRepository.fetchPricesAndFundings()
                }
                launch {
                    val pinnedMexcTokens = pinnedRepository.flow.first()
                        .filter { it.exchangeName1 == ExchangeName.Mexc || it.exchangeName2 == ExchangeName.Mexc }
                        .map { it.token }

                    mexcRepository.fetchFundingsTimeRate(300_000, 3_600_000, pinnedMexcTokens)
                }
                launch {
                    mexcRepository.fetchLimits()
                }

                launch {
                    lBankRepository.fetchPricesAndFundings()
                }
                launch {
                    val pinnedLbankTokens = pinnedRepository.flow.first()
                        .filter { it.exchangeName1 == ExchangeName.LBank || it.exchangeName2 == ExchangeName.LBank }
                        .map { it.token }

                    lBankRepository.fetchLimits(300_000, 3_600_000, pinnedLbankTokens)
                }

                launch {
                    gateRepository.fetchExchange()
                }

                launch {
                    binanceRepository.fetchFutures(0, 0)
                }
                launch {
                    bingxRepository.fetchFutures()
                }
                launch {
                    val pinnedBingxTokens = pinnedRepository.flow.first()
                        .filter { it.exchangeName1 == ExchangeName.Bingx || it.exchangeName2 == ExchangeName.Bingx }
                        .map { it.token }
                    bingxRepository.fetchAllLimits(300_000, 3_600_000, pinnedBingxTokens)
                }
                launch {
                    asterRepository.fetchFutures()
                }
                launch {
                    okxRepository.fetchFutures()
                }
                launch {
                    okxRepository.fetchFundingsTimeRate()
                }

            }
        }
    }
}