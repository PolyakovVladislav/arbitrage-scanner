package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.di.RealtimeSpreadFlowOptimizationConfig
import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.exchange.RealtimeSpreadPair
import dev.poliakov.arbitrage.app.domain.models.exchange.RealtimeSpreadSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.Spread
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import kotlin.math.min

class GetRealtimeSpreadsFlowUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository,
    private val realtimeSpreadFlowOptimizationConfig: RealtimeSpreadFlowOptimizationConfig
) {
    private val tag = "GetRealtimeSpreadsFlowUseCase"
    private val orderBookLimit = 5
    private val maxLagMs = 5_000L

    suspend operator fun invoke(
        token: String,
        exchangeOne: ExchangeName,
        positionTypeOne: PositionType,
        exchangeTwo: ExchangeName,
        positionTypeTwo: PositionType,
    ): Flow<RealtimeSpreadSnapshot> {

        /**
         * История графика:
         * - добавляем ТОЛЬКО когда обе стороны пришли из websocket (orderbook flow),
         *   и обе стороны "fresh" (не старше maxLagMs).
         * - fallback/last используется только для отображения значений (ask/bid),
         *   но НЕ попадает в историю графика.
         */
        val realTimeOpenSpread = ArrayDeque<Spread>()
        val realTimeCloseSpread = ArrayDeque<Spread>()

        var openSpreadSnapshot: List<Spread> = emptyList()
        var closeSpreadSnapshot: List<Spread> = emptyList()

        // Последние известные цены (websocket или fallback из Exchange)
        var lastShortAsk: Double? = null
        var lastShortBid: Double? = null
        var lastLongAsk: Double? = null
        var lastLongBid: Double? = null

        val shortExchange: ExchangeName
        val longExchange: ExchangeName
        when {
            positionTypeOne == PositionType.Short && positionTypeTwo == PositionType.Long -> {
                shortExchange = exchangeOne
                longExchange = exchangeTwo
            }

            positionTypeOne == PositionType.Long && positionTypeTwo == PositionType.Short -> {
                shortExchange = exchangeTwo
                longExchange = exchangeOne
            }

            else -> {
                return flow {
                    emit(
                        RealtimeSpreadSnapshot(
                            LoadStatus.ERROR,
                            getCurrentTimestamp(),
                            IllegalArgumentException(
                                "Invalid position combination: " +
                                        "($exchangeOne: $positionTypeOne) vs ($exchangeTwo: $positionTypeTwo)"
                            )
                        )
                    )
                }
            }
        }

        val shortFlow = getOrderBookFlow(shortExchange, token, orderBookLimit)
        val longFlow = getOrderBookFlow(longExchange, token, orderBookLimit)

        return combine(shortFlow, longFlow) { shortResult, longResult ->
            val now = getCurrentTimestamp()

            // Если upstream уже сказал "Error" — отдаём наружу
            if (shortResult.status == LoadStatus.ERROR) {
                return@combine RealtimeSpreadSnapshot(LoadStatus.ERROR, now, shortResult.error)
            }
            if (longResult.status == LoadStatus.ERROR) {
                return@combine RealtimeSpreadSnapshot(LoadStatus.ERROR, now, longResult.error)
            }

            val shortBook: OrderBook? = shortResult.orderBook
            val longBook: OrderBook? = longResult.orderBook

            val shortTs: Long = shortResult.timestamp
            val longTs: Long = longResult.timestamp
            val combinedTs = min(shortTs, longTs)

            val shortBookValid =
                shortBook != null &&
                        shortBook.bids.isNotEmpty() &&
                        shortBook.asks.isNotEmpty()

            val longBookValid =
                longBook != null &&
                        longBook.bids.isNotEmpty() &&
                        longBook.asks.isNotEmpty()

            val shortFresh = (now - shortTs) <= maxLagMs
            val longFresh = (now - longTs) <= maxLagMs

            // =====================================================================
            // SHORT SIDE: получаем ask/bid + сохраняем last*
            // =====================================================================
            var shortAskValue = Double.NaN
            var shortAskStatus = LoadStatus.LOADING
            var shortAskError: Throwable? = null

            var shortBidValue = Double.NaN
            var shortBidStatus = LoadStatus.LOADING
            var shortBidError: Throwable? = null

            if (shortBookValid && shortFresh) {
                val askPrice = shortBook!!.topAsk.price
                val bidPrice = shortBook.topBid.price

                lastShortAsk = askPrice
                lastShortBid = bidPrice

                shortAskValue = askPrice
                shortAskStatus = LoadStatus.SUCCESS

                shortBidValue = bidPrice
                shortBidStatus = LoadStatus.SUCCESS
            } else {
                // websocket ещё не дал валидных данных или данные устарели
                if (lastShortAsk != null && lastShortBid != null) {
                    // есть последняя известная цена — отдаём как Loading
                    shortAskValue = lastShortAsk!!
                    shortAskStatus = LoadStatus.LOADING

                    shortBidValue = lastShortBid!!
                    shortBidStatus = LoadStatus.LOADING
                } else {
                    // вообще не было данных — берём резерв из Exchange (кэш/HTTP слой)
                    val fallbackExchange = getFallbackExchange(shortExchange, token)
                    if (fallbackExchange == null) {
                        val error =
                            Exception("No cached exchange data for $shortExchange, token=$token")
                        shortAskStatus = LoadStatus.ERROR
                        shortAskError = error
                        shortBidStatus = LoadStatus.ERROR
                        shortBidError = error
                    } else {
                        if (fallbackExchange.ask1Status == LoadStatus.ERROR) {
                            shortAskStatus = LoadStatus.ERROR
                            shortAskError = fallbackExchange.ask1Error
                        } else {
                            val coerced =
                                if (fallbackExchange.ask1.isNaN()) 0.0 else fallbackExchange.ask1
                            lastShortAsk = coerced
                            shortAskValue = coerced
                            shortAskStatus = LoadStatus.LOADING
                        }
                        if (fallbackExchange.bid1Status == LoadStatus.ERROR) {
                            shortBidStatus = LoadStatus.ERROR
                            shortBidError = fallbackExchange.bid1Error
                        } else {
                            val coerced =
                                if (fallbackExchange.bid1.isNaN()) 0.0 else fallbackExchange.bid1
                            lastShortBid = coerced
                            shortBidValue = coerced
                            shortBidStatus = LoadStatus.LOADING
                        }
                    }
                }
            }

            // =====================================================================
            // LONG SIDE: получаем ask/bid + сохраняем last*
            // =====================================================================
            var longAskValue = Double.NaN
            var longAskStatus = LoadStatus.LOADING
            var longAskError: Throwable? = null

            var longBidValue = Double.NaN
            var longBidStatus = LoadStatus.LOADING
            var longBidError: Throwable? = null

            if (longBookValid && longFresh) {
                val askPrice = longBook!!.topAsk.price
                val bidPrice = longBook.topBid.price

                lastLongAsk = askPrice
                lastLongBid = bidPrice

                longAskValue = askPrice
                longAskStatus = LoadStatus.SUCCESS

                longBidValue = bidPrice
                longBidStatus = LoadStatus.SUCCESS
            } else {
                if (lastLongAsk != null && lastLongBid != null) {
                    longAskValue = lastLongAsk!!
                    longAskStatus = LoadStatus.LOADING

                    longBidValue = lastLongBid!!
                    longBidStatus = LoadStatus.LOADING
                } else {
                    val fallbackExchange = getFallbackExchange(longExchange, token)
                    if (fallbackExchange == null) {
                        val error =
                            Exception("No cached exchange data for $longExchange, token=$token")
                        longAskStatus = LoadStatus.ERROR
                        longAskError = error
                        longBidStatus = LoadStatus.ERROR
                        longBidError = error
                    } else {
                        if (fallbackExchange.ask1Status == LoadStatus.ERROR) {
                            longAskStatus = LoadStatus.ERROR
                            longAskError = fallbackExchange.ask1Error
                        } else {
                            val coerced =
                                if (fallbackExchange.ask1.isNaN()) 0.0 else fallbackExchange.ask1
                            lastLongAsk = coerced
                            longAskValue = coerced
                            longAskStatus = LoadStatus.LOADING
                        }
                        if (fallbackExchange.bid1Status == LoadStatus.ERROR) {
                            longBidStatus = LoadStatus.ERROR
                            longBidError = fallbackExchange.bid1Error
                        } else {
                            val coerced =
                                if (fallbackExchange.bid1.isNaN()) 0.0 else fallbackExchange.bid1
                            lastLongBid = coerced
                            longBidValue = coerced
                            longBidStatus = LoadStatus.LOADING
                        }
                    }
                }
            }

            // =====================================================================
            // SPREAD CALC:
            // - считать можно по last* (чтобы UI мог показывать значения),
            // - но В ИСТОРИЮ (список для графика) пишем ТОЛЬКО realtime (оба свежие book’и).
            // =====================================================================
            val canComputeSpread =
                lastShortAsk != null && lastShortBid != null &&
                        lastLongAsk != null && lastLongBid != null

            val bothRealtimeReady = shortBookValid && longBookValid && shortFresh && longFresh

            var spreadHistoryChanged = false

            if (canComputeSpread) {
                val openSpreadValue = (1 - (lastLongAsk!! / lastShortBid!!)).toFloat()
                val closeSpreadValue = (lastLongBid!! / lastShortAsk!! - 1).toFloat()

                if (bothRealtimeReady) {
                    // В историю добавляем только если обе стороны пришли свежими из flow
                    val spreadTimestamp = min(shortTs, longTs)

                    if (realTimeOpenSpread.isEmpty() ||
                        realTimeOpenSpread.last().timestamp +
                        realtimeSpreadFlowOptimizationConfig.minRealtimeSpreadPointIntervalMs <= spreadTimestamp
                    ) {
                        realTimeOpenSpread.addLast(Spread(openSpreadValue, spreadTimestamp))
                        realTimeCloseSpread.addLast(Spread(closeSpreadValue, spreadTimestamp))
                        spreadHistoryChanged = true
                    }

                    if (realTimeOpenSpread.size >
                        realtimeSpreadFlowOptimizationConfig.maxRealtimeSpreadPoints
                    ) {
                        realTimeOpenSpread.removeFirst()
                        realTimeCloseSpread.removeFirst()
                        spreadHistoryChanged = true
                    }
                }
            }

            if (spreadHistoryChanged) {
                openSpreadSnapshot = realTimeOpenSpread.toList()
                closeSpreadSnapshot = realTimeCloseSpread.toList()
            }

            val spreadPair = RealtimeSpreadPair(
                openSpread = openSpreadSnapshot,
                closeSpread = closeSpreadSnapshot,
                shortAsk = shortAskValue,
                shortAskStatus = shortAskStatus,
                shortAskError = shortAskError,
                shortBid = shortBidValue,
                shortBidStatus = shortBidStatus,
                shortBidError = shortBidError,
                longAsk = longAskValue,
                longAskStatus = longAskStatus,
                longAskError = longAskError,
                longBid = longBidValue,
                longBidStatus = longBidStatus,
                longBidError = longBidError,
            )

            // Success — только когда обе стороны реально свежие и пришли из websocket
            val outerIsSuccess =
                bothRealtimeReady &&
                        shortResult.status != LoadStatus.LOADING &&
                        longResult.status != LoadStatus.LOADING &&
                        shortAskStatus == LoadStatus.SUCCESS &&
                        longAskStatus == LoadStatus.SUCCESS

            if (outerIsSuccess) {
                RealtimeSpreadSnapshot(LoadStatus.SUCCESS, combinedTs, pair = spreadPair)
            } else {
                RealtimeSpreadSnapshot(LoadStatus.LOADING, combinedTs, pair = spreadPair)
            }
        }
            .retryWhen { cause, attempt ->
                logDebug(tag) { "retryWhen: $cause, attempt: $attempt" }
                if (cause !is CancellationException) {
                    logError(cause)
                }
                cause !is CancellationException
            }
            .flowOn(Dispatchers.Default)
    }

    // -------------------------------------------------------------------------
    // Fallback через Exchange flow (кэш/HTTP слой)
    // -------------------------------------------------------------------------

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

    private suspend fun getFallbackExchange(
        exchangeName: ExchangeName,
        token: String
    ): Exchange? {
        val listResult = getExchangeFlowByName(exchangeName).first()

        if (listResult.status == LoadStatus.ERROR) {
            return null
        }

        return listResult.exchanges.firstOrNull { it.token == token }
    }

    // -------------------------------------------------------------------------
    // Orderbook flow by exchange
    // -------------------------------------------------------------------------

    private suspend fun getOrderBookFlow(
        exchange: ExchangeName,
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> =
        when (exchange) {
            ExchangeName.LBank -> lBankRepository.getOrderBookFlow(token, limit)
            ExchangeName.Mexc -> mexcRepository.getOrderBookFlow(token, limit)
            ExchangeName.Gate -> gateRepository.getOrderBookFlow(token, limit)
            ExchangeName.Binance -> binanceRepository.getOrderBookFlow(token, limit)
            ExchangeName.Bingx -> bingxRepository.getOrderBookFlow(token, limit)
            ExchangeName.Aster -> asterRepository.getOrderBookFlow(token, limit)
            ExchangeName.Okx -> okxRepository.getOrderBookFlow(token, limit)
        }
}
