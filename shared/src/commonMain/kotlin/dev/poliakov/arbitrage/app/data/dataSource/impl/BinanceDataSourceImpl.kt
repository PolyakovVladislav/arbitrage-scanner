package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.api.BinanceApi
import dev.poliakov.arbitrage.app.data.api.models.binance.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.ExchangeInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.FundingHistoryRateResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.FundingRateInfoResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.MarkPriceResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.SymbolOrderBookTickerResponse
import dev.poliakov.arbitrage.app.data.api.models.binance.Ticker24hResponse
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataSource.BinanceDataSource
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.BinanceRequestController
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.RequestController
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFundingTimeRateData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceVolumeTradeData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.KLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.toBinanceString
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.Order
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.min

class BinanceDataSourceImpl(
    private val api: BinanceApi,
    private val fundingsHistoryDao: FundingsHistoryDao
) : BinanceDataSource {

    private val tag = "BinanceDataSourceImpl"
    private val marketDataRequestController by lazy {
        BinanceRequestController(
            weightLimit = 6000,
            period = "1m",
            requestTimeout = 10_000L,
            throttleTime = 50L
        )
    }
    private val fundingDataRequestController by lazy {
        RequestController<ApiResponse<Any>>(
            context = "BinanceFunding",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    maxRequestsPerPeriod = 500,
                    period = 300_000,
                )
            ),
            requestTimeout = 10_000L,
            throttleTime = 250L
        )
    }

    private val exchangeName = ExchangeNameData.Binance.name
    private val EIGHT_HOURS = 8 * 60 * 60 * 1000L

    private val exchangeInformationMutex = Mutex()
    private val marketDataMutex = Mutex()
    private val askBitTickersMutex = Mutex()
    private val volumeTradesMutex = Mutex()
    private val fundingTimeRateMutex = Mutex()

    override val fundingDataState: MutableStateFlow<Data<List<BinanceFundingData>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    override val futureAskBitTickersDataState: MutableStateFlow<Data<List<BinanceFutureAskBidTicker>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    override val futureVolumesTradeDataState: MutableStateFlow<Data<List<BinanceVolumeTradeData>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    override val futureFundingTimeRateDataState: MutableStateFlow<Data<List<BinanceFundingTimeRateData>>> =
        MutableStateFlow(
            Data.NotInitialized
        )

    private suspend fun <T> executeSafelyWithLogging(
        onError: (Exception) -> T,
        action: suspend () -> T
    ): T? {
        try {
            return action()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logError(tag, e)
            return onError(e)
        }
    }

    override suspend fun fetchAndSetLimits() {
        exchangeInformationMutex.withLock {
            executeSafelyWithLogging(
                onError = { _ -> }
            ) {
                val data = marketDataRequestController.executeSafe(
                    requestWeight = BinanceRequestController.EXCHANGE_INFORMATION_REQUEST_WEIGHT,
                    endpoint = "getExchangeInfo"
                ) {
                    api.getExchangeInformation()
                }
                if (data == null) throw Exception("Exchange information response is null")
                if (data.code != 200) throw Exception("Exchange information response code is not 200")
                if (data.body == null) throw Exception("Exchange information response body is null")
                data.body as ExchangeInformationResponse
                marketDataRequestController.weightLimit =
                    data.body.rateLimits
                        .find { it.rateLimitType == ExchangeInformationResponse.REQUEST_WEIGHT }
                        ?.limit!!
            }
        }
    }

    override suspend fun fetchFuturesMarketData() {
        marketDataMutex.withLock {
            executeSafelyWithLogging(
                onError = { e ->
                    fundingDataState.value = Data.Error(e)
                }
            ) {
                val response = marketDataRequestController.executeSafe(
                    requestWeight = BinanceRequestController.MARKET_PRICE_REQUEST_WEIGHT,
                    endpoint = "getMarkPrices"
                ) {
                    api.getMarkPrices()
                }
                if (response == null) throw Exception("Market data response is null")
                if (response.code != 200) throw Exception("Market data response code is not 200")
                if (response.body == null) throw Exception("Market data response body is null")
                response.body as List<MarkPriceResponse>

                val list = response.body.map { markPrice ->
                    BinanceFundingData(
                        token = markPrice.symbol.removeSuffix("USDT"),
                        fundingFee = markPrice.lastFundingRate,
                        fundingClock = markPrice.nextFundingTime
                    )
                }
                fundingDataState.value = Data.Success(list, getCurrentTimestamp())
            }
        }
    }

    override suspend fun fetchFuturesAskBidTickers() {
        askBitTickersMutex.withLock {
            executeSafelyWithLogging(
                onError = { e ->
                    futureAskBitTickersDataState.value = Data.Error(e)
                }
            ) {
                val response = marketDataRequestController.executeSafe(
                    requestWeight = BinanceRequestController.MARKET_PRICE_REQUEST_WEIGHT,
                    endpoint = "getSymbolOrderBookTickers"
                ) {
                    api.getSymbolOrderBookTickers()
                }
                if (response == null) throw Exception("Ask bid tickers response is null")
                if (response.code != 200) throw Exception("Ask bid tickers response code is not 200")
                if (response.body == null) throw Exception("Ask bid tickers response body is null")
                response.body as List<SymbolOrderBookTickerResponse>

                val list = response.body.map { response ->
                    BinanceFutureAskBidTicker(
                        token = response.symbol.removeSuffix("USDT"),
                        lowestAsk = response.askPrice,
                        highestBid = response.bidPrice
                    )
                }
                futureAskBitTickersDataState.value = Data.Success(list, getCurrentTimestamp())
            }
        }
    }

    override suspend fun fetchFuturesVolumesTrade() {
        volumeTradesMutex.withLock {
            executeSafelyWithLogging(
                onError = { e ->
                    futureVolumesTradeDataState.value = Data.Error(e)
                }
            ) {
                val response = marketDataRequestController.executeSafe(
                    requestWeight = BinanceRequestController.MARKET_PRICE_REQUEST_WEIGHT,
                    endpoint = "get24hTicker"
                ) {
                    api.get24hTicker()
                }
                if (response == null) throw Exception("Futures volume trade response is null")
                if (response.code != 200) throw Exception("Futures volume trade response code is not 200")
                if (response.body == null) throw Exception("Futures volume trade response body is null")
                response.body as List<Ticker24hResponse>

                val list = response.body.map { response ->
                    BinanceVolumeTradeData(
                        token = response.symbol.removeSuffix("USDT"),
                        amount24h = response.quoteVolume
                    )
                }
                futureVolumesTradeDataState.value = Data.Success(list, getCurrentTimestamp())
            }
        }
    }

    override suspend fun fetchFundingTimeRate() {
        fundingTimeRateMutex.withLock {
            executeSafelyWithLogging(
                onError = { e ->
                    logError(tag, e)
                }
            ) {
                val response = fundingDataRequestController.executeSafe(
                    callContext = "BinanceFunding/getFundingInfo"
                ) {
                    api.getFundingInfo()
                }
                if (response == null) throw Exception("Funding time rate response is null")
                if (response.code == 403) {
                    fundingDataRequestController.backOff(30_000)
                    throw Exception("Funding time rate response code is 403. Backoff applied")
                }
                if (response.code != 200) throw Exception("Funding time rate response code is ${response.code}")
                if (response.body == null) throw Exception("Funding time rate response body is null")
                response.body as List<FundingRateInfoResponse>

                val list = response.body.map { response ->
                    BinanceFundingTimeRateData(
                        token = response.symbol.removeSuffix("USDT"),
                        fundingTimeRate = response.fundingIntervalHours * 60 * 60 * 1000L
                    )
                }
                futureFundingTimeRateDataState.value = Data.Success(list, getCurrentTimestamp())
            }
        }
    }

    override suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        startTime: Long,
        endTime: Long,
        limit: Int
    ): Data<FundingHistory> {
        return executeSafelyWithLogging(
            onError = { e ->
                return@executeSafelyWithLogging Data.Error(e)
            }
        ) {
            val response = fundingDataRequestController.executeSafe(
                callContext = "BinanceFunding/getFundingHistory/$token"
            ) {
                api.getFundingHistoryRate(
                    symbol = token + "usdt",
                    startTime = startTime,
                    endTime = endTime,
                    limit = limit
                )
            }
            if (response == null) throw Exception(
                "Funding history rates response is null. " +
                        "Params: symbol=$token, startTime=$startTime, endTime=$endTime, limit=$limit"
            )
            if (response.code == 403) {
                fundingDataRequestController.backOff(30_000)
                throw Exception("Funding time rate response code is 403. Backoff applied")
            }
            if (response.code != 200) throw Exception(
                "Funding history rates response code is ${response.code}. " +
                        "Params: symbol=$token, startTime=$startTime, endTime=$endTime, limit=$limit"
            )
            if (response.body == null) throw Exception(
                "Funding history rates response body is null. " +
                        "Params: symbol=$token, startTime=$startTime, endTime=$endTime, limit=$limit"
            )

            val responseBody =
                (response.body as List<FundingHistoryRateResponse>).sortedByDescending { it.fundingTime }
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
                            val tokenFutureData = futureFundingTimeRateDataState.value.getOrNull()
                                ?.find { it.token == token }
                            if (tokenFutureData != null) {
                                FundingHistory.Funding(
                                    cycle = tokenFutureData.fundingTimeRate,
                                    rate = fundingItemResponse.fundingRate,
                                    settleTime = fundingItemResponse.fundingTime
                                )
                            } else {
                                null
                            }
                        } else {
                            null
                        }
                    }
                }.filterNotNull()

            val storedMeta = fundingsHistoryDao.getMeta(exchangeName, token)
            val currentTimestamp = getCurrentTimestamp()
            val newEarliest = fundingItems.minByOrNull { it.settleTime }?.settleTime

            val earliestSettleTimeSeen: Long
            val isEarliestSettleTimeInitial: Boolean
            if (storedMeta == null) {
                earliestSettleTimeSeen = newEarliest ?: currentTimestamp
                isEarliestSettleTimeInitial =
                    (newEarliest ?: (currentTimestamp - startTime)) > EIGHT_HOURS
            } else {
                earliestSettleTimeSeen = min(
                    newEarliest ?: currentTimestamp,
                    storedMeta.earliestSettleTimeSeen ?: Long.MAX_VALUE
                )
                isEarliestSettleTimeInitial =
                    if (earliestSettleTimeSeen == (newEarliest ?: currentTimestamp)) {
                        (newEarliest ?: currentTimestamp) - startTime > EIGHT_HOURS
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

            return@executeSafelyWithLogging Data.Success(
                finalEntity,
                currentTimestamp
            )
        }!!
    }

    override suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        limit: Int,
        startTime: Long?,
        endTime: Long?
    ): Data<List<KLineData>> {
        return executeSafelyWithLogging(
            onError = { e ->
                return@executeSafelyWithLogging Data.Error(e)
            }
        ) {
            val response = marketDataRequestController.executeSafe(
                requestWeight = BinanceRequestController.getPremiumIndexKlineRequestWeight(limit),
                endpoint = "getKlines/$token"
            ) {
                api.getKlines(
                    symbol = token + "USDT",
                    interval = interval.toBinanceString(),
                    startTime = startTime,
                    endTime = endTime,
                    limit = limit
                )
            }

            if (response == null) throw Exception(
                "Premium index kline response is null. " +
                        "Params: symbol=$token, interval=$interval, startTime=$startTime, endTime=$endTime, limit=$limit"
            )

            if (response.code != 200) throw Exception(
                "Premium index kline response code is ${response.code}. Message: ${response.message} " +
                        "Params: symbol=$token, interval=$interval, startTime=$startTime, endTime=$endTime, limit=$limit"
            )

            if (response.body == null) throw Exception(
                "Premium index kline response body is null. " +
                        "Params: symbol=$token, interval=$interval, startTime=$startTime, endTime=$endTime, limit=$limit"
            )
            val responseBody = response.body as List<KlineResponse>
            val klineDataList = responseBody.map { kline ->
                KLineData(
                    openPrice = kline.open,
                    beginTime = kline.openTime
                )
            }.sortedBy { it.beginTime }

            return@executeSafelyWithLogging Data.Success(
                klineDataList,
                getCurrentTimestamp()
            )
        }!!
    }

    override suspend fun getFuturesOrderBookFlow(
        symbol: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        return flow {
            emit(OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))

            api.getFuturesOrderBookFlow(symbol.lowercase() + "usdt", limit, 100)
                .map { response ->
                    if (response.asks.isEmpty() || response.bids.isEmpty()) {
                        return@map OrderBookSnapshot(
                            LoadStatus.ERROR,
                            getCurrentTimestamp(),
                            Exception("Empty Binance order book for $symbol")
                        )
                    }

                    val orderBook = OrderBook(
                        asks = response.asks.map { ask ->
                            Order(
                                price = ask.price,
                                quantity = ask.quantity
                            )
                        },
                        bids = response.bids.map { bid ->
                            Order(
                                price = bid.price,
                                quantity = bid.quantity
                            )
                        }
                    )

                    OrderBookSnapshot(
                        LoadStatus.SUCCESS,
                        response.eventTime,
                        orderBook = orderBook
                    )
                }
                .collect { emit(it) }
        }
    }


    override suspend fun cleanOldFundingsHistoryData(allowedAge: Long) {
        val cutoff = getCurrentTimestamp() - allowedAge
        fundingsHistoryDao.deleteOldItemsForExchange(exchangeName, cutoff)
        fundingsHistoryDao.deleteMetaWithNoItems()
    }
}
