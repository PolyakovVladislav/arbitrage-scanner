package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.createExchangePair
import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.exchange.SingleExchangePairSnapshot
import dev.poliakov.arbitrage.utils.combineLatestAny
import kotlinx.coroutines.flow.Flow

class GetSingleExchangePairFlowUseCase(
    private val lBankRepository: LBankRepository,
    private val mexcRepository: MexcRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository
) {

    private val tag = "GetSingleExchangePairFlowUseCase"

    operator fun invoke(
        token: String,
        exchangeOne: ExchangeName,
        positionTypeOne: PositionType,
        exchangeTwo: ExchangeName,
        positionTypeTwo: PositionType
    ): Flow<SingleExchangePairSnapshot> {

        val sourceFlow1 = getExchangeFlowByName(exchangeOne)
        val sourceFlow2 = getExchangeFlowByName(exchangeTwo)

        return combineLatestAny(sourceFlow1, sourceFlow2) { result1, result2 ->

            if (result1.status == LoadStatus.ERROR || result2.status == LoadStatus.ERROR) {
                return@combineLatestAny SingleExchangePairSnapshot(LoadStatus.LOADING)
            }

            val exchangeResultShort =
                result1.exchanges.find { it.token == token }
            val exchangeResultLong =
                result2.exchanges.find { it.token == token }

            if (exchangeResultShort == null) {
                return@combineLatestAny SingleExchangePairSnapshot(
                    LoadStatus.ERROR,
                    Exception("No data found for token '$token' on exchange '$exchangeOne'")
                )
            }

            if (exchangeResultLong == null) {
                return@combineLatestAny SingleExchangePairSnapshot(
                    LoadStatus.ERROR,
                    Exception("No data found for token '$token' on exchange '$exchangeTwo'")
                )
            }

            val pair = if (positionTypeOne == PositionType.Short) {
                createExchangePair(exchangeResultShort, exchangeResultLong)
            } else {
                createExchangePair(exchangeResultLong, exchangeResultShort)
            }

            SingleExchangePairSnapshot(pair.status, pair = pair)
        }
    }


    private fun getExchangeFlowByName(name: ExchangeName): Flow<ExchangesSnapshot> =
        when (name) {
            ExchangeName.LBank -> lBankRepository.exchangeFlow
            ExchangeName.Mexc -> mexcRepository.exchangeFlow
            ExchangeName.Gate -> gateRepository.exchangeFlow
            ExchangeName.Binance -> binanceRepository.exchangeFlow
            ExchangeName.Bingx -> bingxRepository.exchangeFlow
            ExchangeName.Aster -> asterRepository.exchangeFlow
            ExchangeName.Okx -> okxRepository.exchangeFlow
        }
}
