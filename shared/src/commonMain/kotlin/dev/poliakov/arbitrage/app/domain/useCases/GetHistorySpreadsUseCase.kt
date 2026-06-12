package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.KLine
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.exchange.Spread
import dev.poliakov.arbitrage.app.domain.models.exchange.SpreadPair
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CancellationException
import kotlin.math.min

class GetHistorySpreadsUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository
) {

    private val tag = "GetHistorySpreadsFlowUseCase"

    /**
     * Load history spreads for the specified number of candles.
     * Automatically calculates the time range based on candle count and interval.
     *
     * @param token Token symbol
     * @param exchangeOne First exchange
     * @param positionTypeOne Position type for first exchange
     * @param exchangeTwo Second exchange
     * @param positionTypeTwo Position type for second exchange
     * @param candleCount Number of candles to load
     * @param interval Time interval for candles
     * @return DataResult containing SpreadPair with calculated spreads
     */
    suspend operator fun invoke(
        token: String,
        exchangeOne: ExchangeName,
        positionTypeOne: PositionType,
        exchangeTwo: ExchangeName,
        positionTypeTwo: PositionType,
        candleCount: Int,
        interval: Interval
    ): DataResult<SpreadPair?> {
        // Calculate time range based on candle count and interval
        val endTime = getCurrentTimestamp()
        val startTime = endTime - (candleCount * interval.timeMillis)

        return invokeWithTimeRange(
            token = token,
            exchangeOne = exchangeOne,
            positionTypeOne = positionTypeOne,
            exchangeTwo = exchangeTwo,
            positionTypeTwo = positionTypeTwo,
            startTime = startTime,
            endTime = endTime,
            interval = interval
        )
    }

    /**
     * Load history spreads for the specified time range.
     * Used internally and for loading additional candles with specific time range.
     */
    suspend fun invokeWithTimeRange(
        token: String,
        exchangeOne: ExchangeName,
        positionTypeOne: PositionType,
        exchangeTwo: ExchangeName,
        positionTypeTwo: PositionType,
        startTime: Long,
        endTime: Long,
        interval: Interval
    ): DataResult<SpreadPair?> {
        return try {

            // ---------------------------
            // Determine short / long side
            // ---------------------------

            val shortExchange: ExchangeName
            val longExchange: ExchangeName
            val shortPosition: PositionType
            val longPosition: PositionType

            when {
                positionTypeOne == PositionType.Short && positionTypeTwo == PositionType.Long -> {
                    shortExchange = exchangeOne
                    shortPosition = positionTypeOne
                    longExchange = exchangeTwo
                    longPosition = positionTypeTwo
                }

                positionTypeOne == PositionType.Long && positionTypeTwo == PositionType.Short -> {
                    shortExchange = exchangeTwo
                    shortPosition = positionTypeTwo
                    longExchange = exchangeOne
                    longPosition = positionTypeOne
                }

                else -> {
                    return DataResult.Error(
                        IllegalArgumentException(
                            "Invalid position combination: ($exchangeOne: $positionTypeOne) vs ($exchangeTwo: $positionTypeTwo)"
                        )
                    )
                }
            }

            // ---------------------------
            // Load kline data
            // ---------------------------

            val shortKline = getKlineData(shortExchange, token, startTime, endTime, interval)
            val longKline = getKlineData(longExchange, token, startTime, endTime, interval)

            // ---------------------------
            // Build result
            // ---------------------------

            buildSpreadPairResult(
                token = token,
                shortExchange = shortExchange,
                shortPosition = shortPosition,
                longExchange = longExchange,
                longPosition = longPosition,
                shortKline = shortKline,
                longKline = longKline
            )

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logError(tag, e)
            DataResult.Error(e)
        }
    }

    /**
     * Get kline data from the appropriate repository
     */
    private suspend fun getKlineData(
        exchange: ExchangeName,
        token: String,
        startTime: Long,
        endTime: Long,
        interval: Interval
    ): DataResult<List<KLine>> {
        return when (exchange) {
            ExchangeName.LBank -> lBankRepository.getKlineData(token, startTime, endTime, interval)
            ExchangeName.Mexc -> mexcRepository.getKlineData(token, startTime, endTime, interval)
            ExchangeName.Gate -> gateRepository.getKlineData(token, startTime, endTime, interval)
            ExchangeName.Binance -> binanceRepository.getKlineData(
                token,
                startTime,
                endTime,
                interval
            )

            ExchangeName.Bingx -> bingxRepository.getKlineData(token, startTime, endTime, interval)
            ExchangeName.Aster -> asterRepository.getKlineData(token, startTime, endTime, interval)
            ExchangeName.Okx -> okxRepository.getKlineData(token, startTime, endTime, interval)
        }
    }

    /**
     * Main logic for building SpreadPair result
     */
    private fun buildSpreadPairResult(
        token: String,
        shortExchange: ExchangeName,
        shortPosition: PositionType,
        longExchange: ExchangeName,
        longPosition: PositionType,
        shortKline: DataResult<List<KLine>>,
        longKline: DataResult<List<KLine>>
    ): DataResult<SpreadPair?> {

        // Handle errors
        if (shortKline is DataResult.Error) {
            return DataResult.Error(
                IllegalStateException(
                    "Failed to load KLine for token '$token' on exchange '$shortExchange' ($shortPosition)",
                    shortKline.extractException()
                )
            )
        }
        if (longKline is DataResult.Error) {
            return DataResult.Error(
                IllegalStateException(
                    "Failed to load KLine for token '$token' on exchange '$longExchange' ($longPosition)",
                    longKline.extractException()
                )
            )
        }

        val shortList = shortKline.getOrNull()
        val longList = longKline.getOrNull()

        // Empty/unavailable data → Loading
        if (shortList.isNullOrEmpty() || longList.isNullOrEmpty()) {
            return DataResult.Loading(
                SpreadPair(emptyList(), emptyList()),
                0
            )
        }

        // Calculate spread
        val openHistory = mutableListOf<Spread>()
        val closeHistory = mutableListOf<Spread>()

        shortList.forEach { s ->
            val m = longList.find { it.beginTime in (s.beginTime - 500)..(s.beginTime + 500) }
            if (m != null) {
                val open = (s.openPrice / m.openPrice - 1).toFloat()
                val close = (1 - s.openPrice / m.openPrice).toFloat()

                openHistory.add(Spread(open, s.beginTime))
                closeHistory.add(Spread(close, s.beginTime))
            }
        }

        val timestamp = min(
            shortKline.extractTimestamp(),
            longKline.extractTimestamp()
        )

        return DataResult.Success(
            SpreadPair(openHistory, closeHistory),
            timestamp
        )
    }
}
