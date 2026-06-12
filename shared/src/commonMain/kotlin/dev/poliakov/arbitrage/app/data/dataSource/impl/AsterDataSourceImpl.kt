package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.api.AsterApi
import dev.poliakov.arbitrage.app.data.api.models.aster.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.FundingHistoryRateResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.FundingRateInfoResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.MarkPriceResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.SymbolOrderBookTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.aster.Ticker24hResponse
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataSource.AsterDataSource
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.RequestController
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFundingTimeRateData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterVolumeTradeData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.KLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.toAsterString
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.Order
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.min

class AsterDataSourceImpl(
    private val api: AsterApi,
    private val fundingsHistoryDao: FundingsHistoryDao
) : AsterDataSource {

    private val tag = "AsterDataSourceImpl"
    private val exchangeName = ExchangeNameData.Aster.name
    private val EIGHT_HOURS = 8 * 60 * 60 * 1000L

    private val marketRequestController by lazy {
        RequestController<ApiResponse<Any>>(
            context = "AsterMarket",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 60_000,
                    maxRequestsPerPeriod = 2400
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50L
        )
    }

    private val futuresDataMutex = Mutex()
    private val askBidTickersDataMutex = Mutex()
    private val volumeTradesMutex = Mutex()
    private val fundingTimeRateDataMutex = Mutex()
    private val limitsFetchDataMutex = Mutex()

    override val fundingDataState: MutableStateFlow<Data<List<AsterFundingData>>> =
        MutableStateFlow(Data.NotInitialized)
    override val askBidTickerDataState: MutableStateFlow<Data<List<AsterFutureAskBidTicker>>> =
        MutableStateFlow(Data.NotInitialized)
    override val futureVolumesTradeDataState: MutableStateFlow<Data<List<AsterVolumeTradeData>>> =
        MutableStateFlow(Data.NotInitialized)
    override val fundingTimeRateDataState: MutableStateFlow<Data<List<AsterFundingTimeRateData>>> =
        MutableStateFlow(Data.NotInitialized)
    override val futuresLimitsState: MutableStateFlow<Data<List<Data<AsterFutureLimitData>>>> =
        MutableStateFlow(Data.NotInitialized)

    private fun handleMarketResponseCode(
        response: ApiResponse<Any>,
        context: String,
        on503: (() -> Unit)? = null
    ) {
        when {
            response.code == 429 -> {
                marketRequestController.backOff(30_000)
                throw Exception("$context response code is 429. Backing off for 30 seconds")
            }

            response.code == 418 -> {
                marketRequestController.backOff(300_000)
                throw Exception("$context response code is 418. Backing off for 5 minutes")
            }

            response.code == 403 -> {
                marketRequestController.backOff(30_000)
                throw Exception("$context response code is 403 (WAF). Backing off for 30 seconds")
            }

            response.code == 503 -> {
                // According to Aster docs this is UNKNOWN execution status.
                // Do not treat it as hard failure for state refresh endpoints.
                marketRequestController.backOff(2_000)
                on503?.invoke()
                    ?: throw Exception("$context response code is 503. Execution status is UNKNOWN")
            }

            response.code in 500..599 -> {
                marketRequestController.backOff(5_000)
                throw Exception("$context response code is ${response.code}. Server-side error")
            }

            response.code != 200 -> {
                throw Exception("$context response code is ${response.code}. Message: ${response.message}")
            }
        }
    }

    override suspend fun fetchFuturesFunding() {
        futuresDataMutex.withLock {
            val response = marketRequestController.execute(
                callContext = "AsterMarket/getMarkPrices"
            ) {
                api.getMarkPrices()
            }
            handleMarketResponseCode(
                response = response,
                context = "Mark prices",
                on503 = {
                    fundingDataState.value = Data.Loading(
                        fundingDataState.value.getOrNull() ?: emptyList(),
                        getCurrentTimestamp()
                    )
                }
            )
            if (response.body == null) throw Exception("Mark prices response body is null")
            response.body as List<MarkPriceResponse>

            val list = response.body
                .filter { it.symbol.endsWith("USDT") }
                .map { data ->
                    AsterFundingData(
                        token = data.symbol.removeSuffix("USDT"),
                        fundingRate = data.lastFundingRate,
                        nextFundingTime = data.nextFundingTime
                    )
                }
            fundingDataState.value = Data.Success(list, getCurrentTimestamp())
        }
    }

    override suspend fun fetchAskBidTickers() {
        askBidTickersDataMutex.withLock {
            val response = marketRequestController.execute(
                callContext = "AsterMarket/getTickers"
            ) {
                api.getSymbolOrderBookTickers()
            }
            handleMarketResponseCode(
                response = response,
                context = "Ask bid tickers",
                on503 = {
                    askBidTickerDataState.value = Data.Loading(
                        askBidTickerDataState.value.getOrNull() ?: emptyList(),
                        getCurrentTimestamp()
                    )
                }
            )
            if (response.body == null) throw Exception("Ask bid tickers response body is null")
            response.body as List<SymbolOrderBookTickerResponse>

            val list = response.body
                .filter { it.symbol.endsWith("USDT") }
                .map { data ->
                    AsterFutureAskBidTicker(
                        token = data.symbol.removeSuffix("USDT"),
                        lowestAsk = data.askPrice,
                        highestBid = data.bidPrice
                    )
                }
            askBidTickerDataState.value = Data.Success(list, getCurrentTimestamp())
        }
    }

    override suspend fun fetchFuturesVolumesTrade() {
        volumeTradesMutex.withLock {
            val response = marketRequestController.execute(
                callContext = "AsterMarket/get24hTicker"
            ) {
                api.get24hTicker()
            }
            handleMarketResponseCode(
                response = response,
                context = "24h ticker",
                on503 = {
                    futureVolumesTradeDataState.value = Data.Loading(
                        futureVolumesTradeDataState.value.getOrNull() ?: emptyList(),
                        getCurrentTimestamp()
                    )
                }
            )
            if (response.body == null) throw Exception("24h ticker response body is null")
            response.body as List<Ticker24hResponse>

            val list = response.body
                .filter { it.symbol.endsWith("USDT") }
                .map { ticker ->
                    AsterVolumeTradeData(
                        token = ticker.symbol.removeSuffix("USDT"),
                        amount24h = ticker.quoteVolume
                    )
                }
            futureVolumesTradeDataState.value = Data.Success(list, getCurrentTimestamp())
        }
    }

    override suspend fun fetchFundingTimeRate() {
        fundingTimeRateDataMutex.withLock {
            val response = marketRequestController.execute(
                callContext = "AsterMarket/getFundingInfo"
            ) {
                api.getFundingInfo()
            }
            handleMarketResponseCode(
                response = response,
                context = "Funding info",
                on503 = {
                    fundingTimeRateDataState.value = Data.Loading(
                        fundingTimeRateDataState.value.getOrNull() ?: emptyList(),
                        getCurrentTimestamp()
                    )
                }
            )
            if (response.body == null) {
                throw Exception("Funding info response body is null")
            }
            response.body as List<FundingRateInfoResponse>

            val list = response.body
                .filter { it.symbol.endsWith("USDT") }
                .map {
                    AsterFundingTimeRateData(
                        token = it.symbol.removeSuffix("USDT"),
                        fundingTimeRate = it.fundingIntervalHours * 3_600_000L
                    )
                }
            fundingTimeRateDataState.value = Data.Success(list, getCurrentTimestamp())
        }
    }

    override suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        limit: Int,
        startTime: Long?,
        endTime: Long?
    ): Data<List<KLineData>> {
        val response = marketRequestController.execute(
            callContext = "AsterMarket/getKlines/$token"
        ) {
            api.getKlines(
                symbol = "${token}USDT",
                interval = interval.toAsterString(),
                startTime = startTime,
                endTime = endTime,
                limit = limit
            )
        }

        handleMarketResponseCode(response = response, context = "Kline")
        if (response.body == null) throw Exception("Kline response body is null")

        val responseBody = response.body as List<KlineResponse>
        val klineDataList = responseBody.map { kline ->
            KLineData(
                openPrice = kline.open,
                beginTime = kline.openTime
            )
        }.sortedBy { it.beginTime }

        return Data.Success(klineDataList, getCurrentTimestamp())
    }

    override suspend fun getFuturesOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        return flow {
            emit(OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))

            api.getFuturesOrderBookFlow(symbol = "${token}usdt", level = limit, updateRateMs = 100)
                .flowOn(Dispatchers.IO)
                .map { response ->
                    if (response.asks.isEmpty() || response.bids.isEmpty()) {
                        return@map OrderBookSnapshot(
                            LoadStatus.ERROR,
                            getCurrentTimestamp(),
                            Exception("Empty Aster order book for $token")
                        )
                    }

                    val orderBook = OrderBook(
                        asks = response.asks.map {
                            Order(
                                price = it.price,
                                quantity = it.quantity
                            )
                        },
                        bids = response.bids.map {
                            Order(
                                price = it.price,
                                quantity = it.quantity
                            )
                        }
                    )

                    OrderBookSnapshot(LoadStatus.SUCCESS, response.eventTime, orderBook = orderBook)
                }
                .catch { e ->
                    logError(tag, token, e)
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
        val response = marketRequestController.execute(
            callContext = "AsterMarket/getFundingRates/$token"
        ) {
            api.getFundingHistoryRate(
                symbol = "${token}USDT",
                startTime = startTime,
                endTime = endTime,
                limit = limit
            )
        }
        handleMarketResponseCode(response = response, context = "Funding history rates")
        if (response.body == null) throw Exception("Funding history rates response body is null")

        response.body as List<FundingHistoryRateResponse>
        val responseBody = response.body.sortedByDescending { it.fundingTime }
        val fundingItems = responseBody
            .mapIndexed { i, fundingItemResponse ->
                if (i != responseBody.lastIndex) {
                    FundingHistory.Funding(
                        cycle = fundingItemResponse.fundingTime - responseBody[i + 1].fundingTime,
                        rate = fundingItemResponse.fundingRate,
                        settleTime = fundingItemResponse.fundingTime
                    )
                } else {
                    if (responseBody.size == 1) {
                        FundingHistory.Funding(
                            cycle = fundingTimeRateDataState.value
                                .getOrNull()
                                ?.find { it.token == token }
                                ?.fundingTimeRate
                                ?: EIGHT_HOURS,
                            rate = fundingItemResponse.fundingRate,
                            settleTime = fundingItemResponse.fundingTime
                        )
                    } else {
                        null
                    }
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
}
