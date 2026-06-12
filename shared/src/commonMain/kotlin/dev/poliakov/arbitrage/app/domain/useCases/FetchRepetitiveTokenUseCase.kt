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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FetchRepetitiveTokenUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository
) {

    private val tag = "FetchRepetitiveTokenUseCase"

    suspend operator fun invoke(
        token: String,
        exchangeName: ExchangeName,
        pricesFetchRate: Long,
        fundingTimeRateFetchRate: Long,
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
                                delay(pricesFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                mexcRepository.fetchFundingTimeRate(token, fundingTimeRateFetchRate)
                                delay(fundingTimeRateFetchRate)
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
                                delay(pricesFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                lBankRepository.fetchLimits(token, limitsFetchRate)
                                delay(limitsFetchRate)
                            }
                        }
                    }

                    ExchangeName.Gate -> {
                        launch {
                            while (isActive) {
                                gateRepository.fetchExchange()
                                delay(pricesFetchRate)
                            }
                        }
                    }

                    ExchangeName.Binance -> {
                        while (isActive) {
                            binanceRepository.fetchFutures(
                                allowedFuturesVolumeTradeDataAge = tradeVolumeFetchRate,
                                allowedFutureFundingTimeRateDataAge = fundingTimeRateFetchRate
                            )
                            delay(pricesFetchRate)
                        }
                    }

                    ExchangeName.Bingx -> {
                        launch {
                            while (isActive) {
                                bingxRepository.fetchFutures()
                                delay(pricesFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                bingxRepository.fetchLimits(token, limitsFetchRate)
                                delay(limitsFetchRate)
                            }
                        }
                    }

                    ExchangeName.Aster -> {
                        launch {
                            while (isActive) {
                                asterRepository.fetchFutures()
                                delay(pricesFetchRate)
                            }
                        }
                    }

                    ExchangeName.Okx -> {
                        launch {
                            while (isActive) {
                                okxRepository.fetchFutures()
                                delay(pricesFetchRate)
                            }
                        }
                        launch {
                            while (isActive) {
                                okxRepository.fetchFundingTimeRate(token)
                                delay(fundingTimeRateFetchRate)
                            }
                        }
                    }
                }
            }
        }
    }
}