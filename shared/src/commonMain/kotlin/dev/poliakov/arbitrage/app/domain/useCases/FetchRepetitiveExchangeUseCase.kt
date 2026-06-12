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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FetchRepetitiveExchangeUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository,
    private val pinnedRepository: PinnedExchangePairsRepository
) {

    private val tag = "FetchRepetitiveExchangeUseCase"

    suspend operator fun invoke(
        exchangeName: ExchangeName,
        pricesAndFundingsFetchRate: Long,
        fundingTimeRatesFetchRate: Long,
        tradeVolumeFetchRate: Long,
        limitsFetchRate: Long
    ) {
        withContext(Dispatchers.Default) {
            coroutineScope {
                when (exchangeName) {
                    ExchangeName.Mexc -> {
                        launch {
                            while (isActive) {
                                mexcRepository.fetchPricesAndFundings()
                                delay(pricesAndFundingsFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                val pinnedMexcTokens = pinnedRepository.flow.first()
                                    .filter { it.exchangeName1 == ExchangeName.Mexc || it.exchangeName2 == ExchangeName.Mexc }
                                    .map { it.token }

                                mexcRepository.fetchFundingsTimeRate(
                                    300_000,
                                    3_600_000,
                                    pinnedMexcTokens
                                )
                                delay(fundingTimeRatesFetchRate)
                            }
                        }

                        launch {
                            while (isActive) {
                                mexcRepository.fetchLimits()
                                delay(limitsFetchRate)
                            }
                        }
                    }

                    ExchangeName.LBank -> {
                        launch {
                            while (isActive) {
                                lBankRepository.fetchPricesAndFundings()
                                delay(pricesAndFundingsFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                val pinnedLbankTokens = pinnedRepository.flow.first()
                                    .filter { it.exchangeName1 == ExchangeName.LBank || it.exchangeName2 == ExchangeName.LBank }
                                    .map { it.token }

                                lBankRepository.fetchLimits(
                                    300_000,
                                    3_600_000,
                                    pinnedLbankTokens
                                )
                                delay(limitsFetchRate)
                            }
                        }
                    }

                    ExchangeName.Gate -> {
                        while (isActive) {
                            gateRepository.fetchExchange()
                            delay(pricesAndFundingsFetchRate)
                        }
                    }

                    ExchangeName.Binance -> {
                        while (isActive) {
                            binanceRepository.fetchFutures(
                                allowedFuturesVolumeTradeDataAge = tradeVolumeFetchRate,
                                allowedFutureFundingTimeRateDataAge = fundingTimeRatesFetchRate
                            )
                            delay(pricesAndFundingsFetchRate)
                        }
                    }

                    ExchangeName.Bingx -> {
                        launch {
                            while (isActive) {
                                bingxRepository.fetchFutures()
                                delay(pricesAndFundingsFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                val pinnedLbankTokens = pinnedRepository.flow.first()
                                    .filter { it.exchangeName1 == ExchangeName.Bingx || it.exchangeName2 == ExchangeName.Bingx }
                                    .map { it.token }
                                bingxRepository.fetchAllLimits(
                                    300_000,
                                    3_600_000,
                                    pinnedLbankTokens
                                )
                                delay(limitsFetchRate)
                            }
                        }
                    }

                    ExchangeName.Aster -> {
                        launch {
                            while (isActive) {
                                asterRepository.fetchFutures()
                                delay(pricesAndFundingsFetchRate)
                            }
                        }
                    }

                    ExchangeName.Okx -> {
                        launch {
                            while (isActive) {
                                okxRepository.fetchFutures()
                                delay(pricesAndFundingsFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                okxRepository.fetchFundingsTimeRate()
                                delay(fundingTimeRatesFetchRate)
                            }
                        }
                    }
                }
            }
        }
    }
}