package dev.poliakov.arbitrage.app.domain.useCases.fundingHistory

import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FetchFundingHistoryUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository
) {

    private val tag = "FetchFundingHistoryUseCase"

    private val FOURTEEN_DAYS = Period.TWO_WEEKS.timeMillis

    suspend operator fun invoke(
        token: String,
        exchangeNameList: List<ExchangeName>
    ): DataResult<Unit> {
        return withContext(Dispatchers.Default) {
            try {
                exchangeNameList.forEach { exchangeName ->
                    when (exchangeName) {
                        ExchangeName.LBank -> {
                            logDebug(tag) { "LBANK: fetching funding history $token" }
                            lBankRepository.fetchFundingHistory(token, FOURTEEN_DAYS)
                            logDebug(tag) { "LBANK: fetching funding history $token FINISH" }
                        }

                        ExchangeName.Mexc -> {
                            logDebug(tag) { "MEXC: fetching funding history $token" }
                            mexcRepository.fetchFundingHistory(token, FOURTEEN_DAYS)
                            logDebug(tag) { "MEXC: fetching funding history $token FINISH" }
                        }

                        ExchangeName.Gate -> {
                            logDebug(tag) { "GATE : fetching funding history $token" }
                            gateRepository.fetchFundingHistory(token, FOURTEEN_DAYS)
                            logDebug(tag) { "GATE: fetching funding history $token FINISH" }
                        }

                        ExchangeName.Binance -> {
                            logDebug(tag) { "BINANCE: fetching funding history $token" }
                            binanceRepository.fetchFundingHistory(token, FOURTEEN_DAYS)
                            logDebug(tag) { "BINANCE: fetching funding history $token FINISH" }
                        }

                        ExchangeName.Bingx -> {
                            logDebug(tag) { "BINGX: fetching funding history $token" }
                            bingxRepository.fetchFundingHistory(token, FOURTEEN_DAYS)
                            logDebug(tag) { "BINGX: fetching funding history $token FINISH" }
                        }

                        ExchangeName.Aster -> {
                            logDebug(tag) { "ASTER: fetching funding history $token" }
                            asterRepository.fetchFundingHistory(token, FOURTEEN_DAYS)
                            logDebug(tag) { "ASTER: fetching funding history $token FINISH" }
                        }

                        ExchangeName.Okx -> {
                            logDebug(tag) { "OKX: fetching funding history $token" }
                            okxRepository.fetchFundingHistory(token, FOURTEEN_DAYS)
                            logDebug(tag) { "OKX: fetching funding history $token FINISH" }
                        }
                    }
                }

                DataResult.Success(
                    Unit,
                    getCurrentTimestamp()
                )
            } catch (e: Throwable) {
                logError(tag, e)
                return@withContext DataResult.Error(e)
            }
        }
    }
}