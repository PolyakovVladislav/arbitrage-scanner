package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.api.OkxApi
import dev.poliakov.arbitrage.app.data.api.models.okx.OkxApiResponse
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataSource.OkxDataSource
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.RequestController
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.KLineData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.OkxFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.OkxFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.toOkxString
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.Order
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.replacingFirstMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.min

class OkxDataSourceImpl(
    private val api: OkxApi,
    private val fundingsHistoryDao: FundingsHistoryDao,
) : OkxDataSource {

    private val tag = "OkxDataSourceImpl"
    private val exchangeName = ExchangeNameData.Okx.name
    private val EIGHT_HOURS = 8 * 60 * 60 * 1000L

    private val marketRequestController by lazy {
        RequestController<Any>(
            context = "OkxMarket",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2_000,
                    maxRequestsPerPeriod = 20
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50L
        )
    }

    private val fundingRequestController by lazy {
        RequestController<Any>(
            context = "OkxFunding",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2_000,
                    maxRequestsPerPeriod = 10
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 100L
        )
    }

    private val klineRequestController by lazy {
        RequestController<Any>(
            context = "OkxKline",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2_000,
                    maxRequestsPerPeriod = 40
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 100L
        )
    }

    private val fundingHistoryRequestController by lazy {
        RequestController<Any>(
            context = "OkxFundingHistory",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2_000,
                    maxRequestsPerPeriod = 10
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 100L
        )
    }

    // TODO: OKX funding rate and funding history limits also have per-instrumentId constraints.
    //       Current controllers apply only global rate limiting and do not enforce per-instId buckets yet.

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> RequestController<Any>.executeTyped(
        callContext: String? = null,
        request: suspend () -> T
    ): T = this.execute(callContext = callContext) { request() as Any } as T

    private val tickersMutex = Mutex()
    private val fetchFundingsMutex = Mutex()
    private val fetchFundingMutex = Mutex()

    override val fundingDataState: MutableStateFlow<Data<List<Data<OkxFundingData>>>> =
        MutableStateFlow(Data.NotInitialized)
    override val askBidTickerDataState: MutableStateFlow<Data<List<OkxFutureAskBidTicker>>> =
        MutableStateFlow(Data.NotInitialized)

    private fun <T> handleOkxResponse(
        response: OkxApiResponse<T>,
        context: String,
        on503: (() -> Unit)? = null
    ) {
        if (response.isRateLimited) {
            marketRequestController.backOff(5_000)
            throw Exception("$context: OKX rate limited (50011). Backing off.")
        }
        when {
            response.httpCode == 429 -> {
                marketRequestController.backOff(10_000)
                throw Exception("$context: HTTP 429. Backing off.")
            }

            response.httpCode == 503 -> {
                marketRequestController.backOff(2_000)
                on503?.invoke() ?: throw Exception("$context: HTTP 503.")
            }

            response.httpCode in 500..599 -> {
                marketRequestController.backOff(5_000)
                throw Exception("$context: HTTP ${response.httpCode}. Server error.")
            }

            response.httpCode != 200 -> {
                throw Exception("$context: HTTP ${response.httpCode}. ${response.message}")
            }

            !response.isOkxSuccess -> {
                throw Exception("$context: OKX code=${response.okxCode}, msg=${response.message}")
            }
        }
    }

    private fun tokenFromInstId(instId: String): String =
        instId.removeSuffix("-USDT-SWAP")

    private fun instIdFromToken(token: String): String =
        "$token-USDT-SWAP"

    override suspend fun fetchAskBidTickers() {
        tickersMutex.withLock {
            val response = marketRequestController.executeTyped(
                callContext = "Okx/getTickers"
            ) {
                api.getTickers("SWAP")
            }
            handleOkxResponse(response, "Tickers")
            if (response.body == null) throw Exception("Tickers response body is null")

            val list = response.body
                .filter { it.instId.endsWith("-USDT-SWAP") }
                .map { t ->
                    val volBase = t.volCcy24h ?: 0.0
                    val lastPrice = t.last ?: 0.0
                    OkxFutureAskBidTicker(
                        token = tokenFromInstId(t.instId),
                        lowestAsk = t.askPx ?: 0.0,
                        highestBid = t.bidPx ?: 0.0,
                        amount24h = volBase * lastPrice
                    )
                }
            askBidTickerDataState.value = Data.Success(list, getCurrentTimestamp())
        }
    }

    override suspend fun fetchFundings() {
        fetchFundingsMutex.withLock {
            val resp = fundingRequestController.executeTyped(
                callContext = "Okx/getFundingRate/ANY"
            ) {
                api.getFundingRate("ANY")
            }

            handleOkxResponse(resp, "Funding rate fetch for ANY")
            if (resp.body == null) {
                throw Exception("OKX: Error getting funding rates for ANY, code=${resp.okxCode}, msg=${resp.message}")
            }

            val now = getCurrentTimestamp()
            val fundingsList = resp.body
                .filter { it.instId.endsWith("-USDT-SWAP") }
                .mapNotNull { fr ->
                    val token = tokenFromInstId(fr.instId)
                    val rate = fr.fundingRate ?: return@mapNotNull null
                    val fundingTime = fr.fundingTime ?: return@mapNotNull null
                    val previousFundingTime =
                        fr.prevFundingTime ?: return@mapNotNull null

                    val interval = fundingTime - previousFundingTime
                    val fundingTimeRate = if (interval > 0) interval else EIGHT_HOURS

                    Data.Success(
                        OkxFundingData(
                            token = token,
                            fundingRate = rate,
                            fundingTime = fundingTime,
                            fundingTimeRate = fundingTimeRate
                        ),
                        now
                    )
                }

            fundingDataState.value = Data.Success(fundingsList, now)
        }
    }

    override suspend fun fetchFunding(token: String, useCacheAllowedAge: Long) {
        fetchFundingMutex.withLock {
            val instId = instIdFromToken(token)

            val resp = fundingRequestController.executeTyped(
                callContext = "Okx/getFundingRate/$instId"
            ) {
                api.getFundingRate(instId)
            }

            handleOkxResponse(resp, "Funding rate")
            if (resp.body == null) {
                throw Exception("OKX: Error getting funding rate: $token, code=${resp.okxCode}, msg=${resp.message}")
            }

            val fr = resp.body.first()
            val rate = fr.fundingRate
            val fundingTime = fr.fundingTime
            val previousFundingTime = fr.prevFundingTime

            if (rate == null || fundingTime == null || previousFundingTime == null) {
                throw Exception("OKX: Invalid funding rate data for $token")
            }

            val interval = fundingTime - previousFundingTime
            val fundingTimeRate = if (interval > 0) interval else EIGHT_HOURS

            val data = Data.Success(
                OkxFundingData(
                    token = token,
                    fundingRate = rate,
                    fundingTime = fundingTime,
                    fundingTimeRate = fundingTimeRate
                ),
                getCurrentTimestamp()
            )

            when (val oldResult = fundingDataState.value) {
                is Data.Error -> fundingDataState.value = Data.Success(
                    listOf(data),
                    getCurrentTimestamp()
                )

                is Data.Loading -> {
                    fundingDataState.value = Data.Loading(
                        oldResult.data.replacingFirstMatch(data) { it.getOrNull()?.token == token },
                        oldResult.timestamp
                    )
                }

                Data.NotInitialized -> fundingDataState.value = Data.Success(
                    listOf(data),
                    getCurrentTimestamp()
                )

                is Data.Success -> {
                    fundingDataState.value = Data.Success(
                        oldResult.data.replacingFirstMatch(data) { it.getOrNull()?.token == token },
                        oldResult.timestamp
                    )
                }
            }
        }
    }

    override suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        limit: Int,
        startTime: Long?,
        endTime: Long?
    ): Data<List<KLineData>> {
        val instId = instIdFromToken(token)
        val bar = interval.toOkxString()
        val effectiveLimit = min(limit, 300)

        val response = klineRequestController.executeTyped(
            callContext = "Okx/getCandles/$token"
        ) {
            api.getCandles(
                instId = instId,
                bar = bar,
                after = endTime?.toString(),
                before = startTime?.toString(),
                limit = effectiveLimit
            )
        }

        handleOkxResponse(response, "Candles")
        if (response.body == null) throw Exception("Candles response body is null")

        val klineDataList = response.body.map { candle ->
            KLineData(
                openPrice = candle.open.toDouble(),
                beginTime = candle.ts
            )
        }.sortedBy { it.beginTime }

        return Data.Success(klineDataList, getCurrentTimestamp())
    }

    override suspend fun getFuturesOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        val instId = instIdFromToken(token)
        return flow {
            emit(OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))
            api.getOrderBookFlow(instId = instId, channel = "books5")
                .map { response ->
                    if (response.asks.isEmpty() || response.bids.isEmpty()) {
                        return@map OrderBookSnapshot(
                            LoadStatus.ERROR,
                            getCurrentTimestamp(),
                            Exception("Empty OKX order book for $token")
                        )
                    }
                    val orderBook = OrderBook(
                        asks = response.asks.map {
                            Order(price = it.price, quantity = it.size)
                        },
                        bids = response.bids.map {
                            Order(price = it.price, quantity = it.size)
                        }
                    )
                    OrderBookSnapshot(
                        LoadStatus.SUCCESS,
                        response.ts ?: getCurrentTimestamp(),
                        orderBook = orderBook
                    )
                }
                .catch { e ->
                    logError(tag, "OrderBook error for $token", e)
                    emit(OrderBookSnapshot(LoadStatus.ERROR, getCurrentTimestamp(), e))
                }
                .collect { emit(it) }
        }
    }

    override suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        startTime: Long?,
        endTime: Long?,
        limit: Int?
    ): Data<FundingHistory> {
        val instId = instIdFromToken(token)
        val effectiveLimit = min(limit ?: 100, 100)

        val response = fundingHistoryRequestController.executeTyped(
            callContext = "Okx/getFundingRateHistory/$token"
        ) {
            api.getFundingRateHistory(
                instId = instId,
                before = startTime?.toString(),
                after = endTime?.toString(),
                limit = effectiveLimit
            )
        }
        handleOkxResponse(response, "Funding history")
        if (response.body == null) throw Exception("Funding history response body is null")

        val responseBody = response.body.sortedByDescending {
            it.fundingTime ?: 0L
        }

        val fundingItems = responseBody
            .mapIndexed { i, item ->
                val settleTime = item.fundingTime ?: return@mapIndexed null
                val rate = item.fundingRate ?: return@mapIndexed null
                if (i != responseBody.lastIndex) {
                    val prevSettleTime =
                        responseBody[i + 1].fundingTime ?: return@mapIndexed null
                    FundingHistory.Funding(
                        cycle = settleTime - prevSettleTime,
                        rate = rate,
                        settleTime = settleTime
                    )
                } else {
                    if (responseBody.size == 1) {
                        val tokenFutureData = fundingDataState.value
                            .getOrNull()
                            ?.find { it.getOrNull()?.token == token }
                            ?.getOrNull()
                        if (tokenFutureData != null) {
                            FundingHistory.Funding(
                                cycle = tokenFutureData.fundingTimeRate,
                                rate = rate,
                                settleTime = settleTime
                            )
                        } else null
                    } else null
                }
            }.filterNotNull()

        val storedMeta = fundingsHistoryDao.getMeta(exchangeName, token)
        val currentTimestamp = getCurrentTimestamp()
        val newEarliest = fundingItems.minByOrNull { it.settleTime }?.settleTime
        val referenceTime = startTime ?: currentTimestamp

        val earliestSettleTimeSeen: Long
        val isEarliestSettleTimeInitial: Boolean
        if (storedMeta == null) {
            earliestSettleTimeSeen = newEarliest ?: currentTimestamp
            isEarliestSettleTimeInitial =
                (newEarliest ?: (currentTimestamp - referenceTime)) > EIGHT_HOURS
        } else {
            earliestSettleTimeSeen = min(
                newEarliest ?: currentTimestamp,
                storedMeta.earliestSettleTimeSeen ?: Long.MAX_VALUE
            )
            isEarliestSettleTimeInitial =
                if (earliestSettleTimeSeen == (newEarliest ?: currentTimestamp)) {
                    (newEarliest ?: currentTimestamp) - referenceTime > EIGHT_HOURS
                } else {
                    storedMeta.isEarliestSettleTimeInitial
                }
        }

        fundingsHistoryDao.insertItems(exchangeName, token, fundingItems)
        fundingsHistoryDao.upsertMeta(
            exchangeName = exchangeName,
            token = token,
            updateTimestamp = currentTimestamp,
            earliestSettleTimeSeen = earliestSettleTimeSeen,
            isEarliestSettleTimeInitial = isEarliestSettleTimeInitial
        )

        val finalEntity = FundingHistory(
            id = storedMeta?.id ?: 0,
            exchangeName = ExchangeName.valueOf(exchangeName),
            token = token,
            list = fundingItems,
            updateTimestamp = currentTimestamp,
            earliestSettleTimeSeen = earliestSettleTimeSeen,
            isEarliestSettleTimeInitial = isEarliestSettleTimeInitial
        )
        return Data.Success(finalEntity, currentTimestamp)
    }

    override suspend fun cleanOldFundingsData(allowedAge: Long) {
        // No-op: cache removed, funding data is fetched in bulk via ANY
    }
}
