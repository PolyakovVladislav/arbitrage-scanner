package dev.poliakov.arbitrage.app.data.dataSource.impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.poliakov.arbitrage.app.data.api.BingxApi
import dev.poliakov.arbitrage.app.data.api.models.bingx.ApiResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxKlinesResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxLeverageResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxPremiumIndexResponse
import dev.poliakov.arbitrage.app.data.api.models.bingx.BingxTickerResponse
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.LimitsCacheDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.LimitsCacheEntity
import dev.poliakov.arbitrage.app.data.dataSource.BingxDataSource
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.RequestController
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.KLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.toBingxString
import dev.poliakov.arbitrage.app.data.security.UserPreferencesCryptoService
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.Order
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.replacingFirstMatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.min

private const val BINGX_RATE_LIMIT_DISABLED_CODE = 100410

private fun getBackoffMsFor100410(message: String?, currentTimestamp: Long): Long {
    val unblockTimestamp =
        Regex("unblocked after (\\d+)").find(message ?: "")?.groupValues?.get(1)?.toLongOrNull()
    return if (unblockTimestamp != null) {
        (unblockTimestamp - currentTimestamp).coerceAtLeast(1000)
    } else {
        60_000L
    }
}

class BingxDataSourceImpl(
    private val api: BingxApi,
    private val fundingsHistoryDao: FundingsHistoryDao,
    private val limitsCacheDao: LimitsCacheDao,
    private val userPreferencesDataStore: DataStore<Preferences>,
    private val userPreferencesCryptoService: UserPreferencesCryptoService
) : BingxDataSource {

    private val tag = "BingxDataSourceImpl"

    private val exchangeName = ExchangeNameData.Bingx.name

    private val marketRequestController by lazy {
        RequestController<ApiResponse<Any>>(
            context = "BingxMarket",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 250,
                    maxRequestsPerPeriod = 10
                ),
                RequestController.RequestLimit(
                    period = 10_000,
                    maxRequestsPerPeriod = 500
                ),
                RequestController.RequestLimit(
                    period = 60_000,
                    maxRequestsPerPeriod = 1000
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50L
        )
    }

    private val tradeRequestController by lazy {
        RequestController<ApiResponse<Any>>(
            context = "BingxTrade",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 10_000,
                    maxRequestsPerPeriod = 300
                ),
            ),
            requestTimeout = 10_000,
            throttleTime = 50L
        )
    }

    private val futuresDataMutex = Mutex()
    private val askBidTickersDataMutex = Mutex()
    private val allLimitsFetchDataMutex = Mutex()
    private val limitsFetchDataMutex = Mutex()

    override val fundingDataState: MutableStateFlow<Data<List<BingxFundingData>>> =
        MutableStateFlow(
            Data.NotInitialized
        )

    override val askBidTickerDataState: MutableStateFlow<Data<List<BingxFutureAskBidTicker>>> =
        MutableStateFlow(
            Data.NotInitialized
        )

    override val futuresLimitsState: MutableStateFlow<Data<List<Data<BingxFutureLimitData>>>> =
        MutableStateFlow(
            Data.NotInitialized
        )

    override suspend fun fetchFuturesFunding() {
        futuresDataMutex.withLock {

            val response = marketRequestController.execute(
                callContext = "BingxMarket/getPremiumIndex"
            ) {
                api.getPremiumIndex()
            }
            if (response.code == 429) {
                marketRequestController.backOff(30_000)
                throw Exception("Premium index response code is 429. Backing off for 30 seconds")
            }
            if (response.code == 418) {
                marketRequestController.backOff(300_000)
                throw Exception("Premium index response code is 418. Backing off for 5 minutes")
            }
            if (response.code == BINGX_RATE_LIMIT_DISABLED_CODE) {
                marketRequestController.backOff(
                    getBackoffMsFor100410(
                        response.message,
                        getCurrentTimestamp()
                    )
                )
                throw Exception("Premium index response code is $BINGX_RATE_LIMIT_DISABLED_CODE. Message: ${response.message}")
            }
            if (response.code != 0) throw Exception("Premium index response code is ${response.code}. Message: ${response.message}")
            if (response.body == null) throw Exception("Premium index response body is null")
            response.body as List<BingxPremiumIndexResponse.BingxPremiumIndexData>

            val list = response.body
                .filter { it.symbol.contains("USDT") }
                .map { data ->
                    BingxFundingData(
                        token = data.symbol.removeSuffix("-USDT"),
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
                callContext = "BingxMarket/getTickers"
            ) {
                api.getTickers()
            }
            if (response.code == 429) {
                marketRequestController.backOff(30_000)
                throw Exception("Ask bid tickers response code is 429. Backing off for 30 seconds")
            }
            if (response.code == 418) {
                marketRequestController.backOff(300_000)
                throw Exception("Ask bid tickers response code is 418. Backing off for 5 minutes")
            }
            if (response.code == BINGX_RATE_LIMIT_DISABLED_CODE) {
                marketRequestController.backOff(
                    getBackoffMsFor100410(
                        response.message,
                        getCurrentTimestamp()
                    )
                )
                throw Exception("Ask bid tickers response code is $BINGX_RATE_LIMIT_DISABLED_CODE. Message: ${response.message}")
            }
            if (response.code != 0) throw Exception("Ask bid tickers response code is ${response.code}. Message: ${response.message}")
            if (response.body == null) throw Exception("Ask bid tickers response body is null")
            response.body as List<BingxTickerResponse.BingxTickerData>

            val list = response.body
                .filter { it.symbol.contains("USDT") }
                .map { data ->
                    BingxFutureAskBidTicker(
                        token = data.symbol.removeSuffix("-USDT"),
                        lowestAsk = data.askPrice,
                        highestBid = data.bidPrice,
                        amountTrade24h = data.quoteVolume
                    )
                }
            askBidTickerDataState.value = Data.Success(list, getCurrentTimestamp())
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
            callContext = "BingxMarket/getKlines/$token"
        ) {
            api.getKlines(
                symbol = "$token-USDT",
                interval = interval.toBingxString(),
                startTime = startTime,
                endTime = endTime,
                limit = limit
            )
        }

        if (response.code == 429) {
            marketRequestController.backOff(30_000)
            throw Exception("Kline response code is 429. Backing off for 30 seconds")
        }
        if (response.code == 418) {
            marketRequestController.backOff(300_000)
            throw Exception("Kline response code is 418. Backing off for 5 minutes")
        }
        if (response.code == BINGX_RATE_LIMIT_DISABLED_CODE) {
            marketRequestController.backOff(
                getBackoffMsFor100410(
                    response.message,
                    getCurrentTimestamp()
                )
            )
            throw Exception("Kline response code is $BINGX_RATE_LIMIT_DISABLED_CODE. Message: ${response.message}")
        }
        if (response.code != 0) throw Exception(
            "Kline response code is ${response.code}. Message: ${response.message}"
        )

        if (response.body == null) throw Exception(
            "Kline response body is null"
        )
        val responseBody = response.body as List<BingxKlinesResponse.BingxKlineData>
        val klineDataList = responseBody.map { kline ->
            KLineData(
                openPrice = kline.open,
                beginTime = kline.time
            )
        }.sortedBy { it.beginTime }

        return Data.Success(
            klineDataList,
            getCurrentTimestamp()
        )
    }

    override suspend fun fetchAllLimits(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>,
    ) {
        allLimitsFetchDataMutex.withLock {
            val currentTimestamp = getCurrentTimestamp()
            val priorityTokenSet = priorityTokens.toHashSet()
            val tokens = askBidTickerDataState
                .value
                .getOrNull()
                ?.map { it.token }
                ?: run {
                    fetchAskBidTickers()
                    askBidTickerDataState
                        .value
                        .getOrNull()
                        ?.map { it.token }
                } ?: throw Exception("Cant get token list for fetching limits")

            val cachedLimits = mutableListOf<Data<BingxFutureLimitData>>()
            if (useCacheAllowedAndUpdateAge > 0) {
                cachedLimits.addAll(
                    limitsCacheDao
                        .getByExchange(exchangeName)
                        .flowOn(Dispatchers.IO)
                        .first()
                        .filter { cachedLimitsItem ->
                            currentTimestamp <= cachedLimitsItem.timestamp + useCacheAllowedAndUpdateAge
                        }
                        .map { cachedLimitsItem ->
                            val dataItem = BingxFutureLimitData(
                                token = cachedLimitsItem.token,
                                limitLong = cachedLimitsItem.limitLong,
                                limitShort = cachedLimitsItem.limitShort
                            )
                            if (currentTimestamp - cachedLimitsItem.timestamp in useCacheAllowedAge..useCacheAllowedAndUpdateAge) {
                                Data.Loading(
                                    dataItem,
                                    cachedLimitsItem.timestamp
                                )
                            } else {
                                Data.Success(
                                    dataItem,
                                    cachedLimitsItem.timestamp
                                )
                            }

                        }
                )
                futuresLimitsState.value = Data.Loading(
                    cachedLimits,
                    currentTimestamp
                )
            }

            val cachedLimitsByToken = HashMap<String, Data<BingxFutureLimitData>>(cachedLimits.size)
            cachedLimits.forEach { cachedLimit ->
                val token = cachedLimit.getOrNull()?.token ?: return@forEach
                if (cachedLimitsByToken.containsKey(token).not()) {
                    cachedLimitsByToken[token] = cachedLimit
                }
            }

            val outdatedTokens = if (useCacheAllowedAndUpdateAge > 0) {
                tokens.filter { token ->
                    val cachedToken = cachedLimitsByToken[token]
                    if (cachedToken == null) {
                        token !in priorityTokenSet
                    } else {
                        currentTimestamp - cachedToken.extractTimestamp() in useCacheAllowedAge..useCacheAllowedAndUpdateAge &&
                                token !in priorityTokenSet
                    }
                }
            } else {
                tokens.filter { token -> token !in priorityTokenSet }
            }

            (priorityTokens + outdatedTokens).forEach { token ->
                try {
                    fetchLimits(token, 0)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logError(tag, token, e)
                }
            }

            futuresLimitsState.value = Data.Success(
                futuresLimitsState.value.getOrNull() ?: throw Exception(
                    IllegalStateException("Futures limits value is null")
                ),
                getCurrentTimestamp()
            )
        }
    }

    override suspend fun fetchLimits(token: String, useCacheAllowedAge: Long) {
        limitsFetchDataMutex.withLock {
            val cachedToken = if (useCacheAllowedAge > 0) {
                limitsCacheDao
                    .getByExchange(exchangeName)
                    .flowOn(Dispatchers.IO)
                    .first()
                    .filter { cachedLimitsItem ->
                        cachedLimitsItem.token == token &&
                                getCurrentTimestamp() <= cachedLimitsItem.timestamp + useCacheAllowedAge
                    }
                    .map { cachedLimitsItem ->
                        Data.Success(
                            BingxFutureLimitData(
                                token = cachedLimitsItem.token,
                                limitLong = cachedLimitsItem.limitLong,
                                limitShort = cachedLimitsItem.limitShort
                            ),
                            cachedLimitsItem.timestamp
                        )
                    }.firstOrNull()
            } else {
                null
            }

            val data = if (cachedToken != null) {
                cachedToken
            } else {
                val credentials = getBingxApiCredentials() ?: throw Exception(
                    "BingX API keys are not configured"
                )
                val response = tradeRequestController.execute(
                    callContext = "BingxTrade/getLeverageAndLimits/$token"
                ) {
                    api.getLeverageAndLimits(
                        symbol = "$token-USDT",
                        apiPublicKey = credentials.first,
                        apiSecretKey = credentials.second,
                        timestamp = getCurrentTimestamp()
                    )
                }

                if (response == null) throw Exception("Trade rule response is null")
                if (response.code == 429) {
                    tradeRequestController.backOff(30_000)
                    throw Exception("Trade rule response code is 429. Backing off for 30 seconds")
                }
                if (response.code == 418) {
                    tradeRequestController.backOff(300_000)
                    throw Exception("Trade rule response code is 418. Backing off for 5 minutes")
                }
                if (response.code == BINGX_RATE_LIMIT_DISABLED_CODE) {
                    tradeRequestController.backOff(
                        getBackoffMsFor100410(
                            response.message,
                            getCurrentTimestamp()
                        )
                    )
                    throw Exception("Trade rule response code is $BINGX_RATE_LIMIT_DISABLED_CODE. Message: ${response.message}")
                }
                if (response.code != 0) throw Exception("Trade rule response code is ${response.code}. Message: ${response.message}")
                if (response.body == null) throw Exception("Trade rule response body is null")
                response.body as BingxLeverageResponse.LeverageData

                val limitShort = response.body.maxPositionShortVal.toDouble()
                val limitLong = response.body.maxPositionLongVal.toDouble()
                withContext(Dispatchers.IO) {
                    limitsCacheDao.insert(
                        LimitsCacheEntity(
                            token = token,
                            exchangeName = exchangeName,
                            limitLong = limitLong,
                            limitShort = limitShort,
                            timestamp = getCurrentTimestamp()
                        )
                    )
                }

                Data.Success(
                    BingxFutureLimitData(
                        token = token,
                        limitLong = limitLong,
                        limitShort = limitShort
                    ),
                    getCurrentTimestamp()
                )

            }

            when (val oldResult = futuresLimitsState.value) {
                is Data.Error -> futuresLimitsState.value = Data.Success(
                    listOf(data),
                    getCurrentTimestamp()
                )

                is Data.Loading -> {
                    futuresLimitsState.value = Data.Loading(
                        oldResult.data.replacingFirstMatch(data) { it.getOrNull()?.token == token },
                        oldResult.timestamp
                    )
                }

                Data.NotInitialized -> futuresLimitsState.value = Data.Success(
                    listOf(data),
                    getCurrentTimestamp()
                )

                is Data.Success -> {
                    futuresLimitsState.value = Data.Success(
                        oldResult.data.replacingFirstMatch(data) { it.getOrNull()?.token == token },
                        oldResult.timestamp
                    )
                }
            }
        }
    }

    override suspend fun hasTradeApiCredentials(): Boolean = getBingxApiCredentials() != null

    private suspend fun getBingxApiCredentials(): Pair<String, String>? {
        return runCatching {
            val preferences = userPreferencesDataStore.data.first()
            val publicKey = preferences[UserPreferencesKeys.bingxApiPublicKey]
                ?.let { userPreferencesCryptoService.decrypt(it) }
                ?.trim()
                .orEmpty()
            val secretKey = preferences[UserPreferencesKeys.bingxApiSecretKey]
                ?.let { userPreferencesCryptoService.decrypt(it) }
                ?.trim()
                .orEmpty()
            if (publicKey.isBlank() || secretKey.isBlank()) null
            else publicKey to secretKey
        }.getOrNull()
    }

    override suspend fun getFuturesOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        return flow {
            emit(OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))

            api.getFuturesOrderBookFlow(symbol = "$token-USDT", limit = limit, interval = 100)
                .flowOn(Dispatchers.IO)
                .map { response ->
                    val responseBody = response.data
                    if (responseBody.asks.isEmpty() || responseBody.bids.isEmpty()) {
                        return@map OrderBookSnapshot(
                            LoadStatus.ERROR,
                            getCurrentTimestamp(),
                            Exception("Empty BingX order book for $token")
                        )
                    }

                    val orderBook = OrderBook(
                        asks = responseBody.asks.map { ask ->
                            Order(
                                price = ask.first().toDouble(),
                                quantity = ask.first().toDouble()
                            )
                        },
                        bids = responseBody.bids.map { bid ->
                            Order(
                                price = bid.first().toDouble(),
                                quantity = bid.first().toDouble()
                            )
                        }
                    )

                    OrderBookSnapshot(LoadStatus.SUCCESS, response.ts, orderBook = orderBook)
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
            callContext = "BingxMarket/getFundingRates/$token"
        ) {
            api.getFundingRates(
                symbol = "$token-USDT",
                startTime = startTime,
                endTime = endTime,
                limit = limit
            )
        }
        if (response.code == 429) {
            marketRequestController.backOff(5_000)
            throw Exception("Funding history rates response code is 429. Backing off for 5 seconds")
        }
        if (response.code == 418) {
            marketRequestController.backOff(300_000)
            throw Exception("Funding history rates response code is 418. Backing off for 5 minutes")
        }
        if (response.code == BINGX_RATE_LIMIT_DISABLED_CODE) {
            marketRequestController.backOff(
                getBackoffMsFor100410(
                    response.message,
                    getCurrentTimestamp()
                )
            )
            throw Exception("Funding history rates response code is $BINGX_RATE_LIMIT_DISABLED_CODE. Message: ${response.message}")
        }
        if (response.code != 0) throw Exception("Funding history rates response code is ${response.code}. Message: ${response.message}")
        if (response.body == null) throw Exception("Funding history rates response body is null")

        response.body as List<BingxFundingRateResponse.BingxFundingRateData>
        val responseBody =
            response.body.sortedByDescending { it.fundingTime }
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
                            cycle = Period.FOUR_HOURS.timeMillis,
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
                (newEarliest ?: (currentTimestamp - referenceTime)) > Period.EIGHT_HOURS.timeMillis
        } else {
            earliestSettleTimeSeen = min(
                newEarliest ?: currentTimestamp,
                storedMeta.earliestSettleTimeSeen ?: Long.MAX_VALUE
            )
            isEarliestSettleTimeInitial =
                if (earliestSettleTimeSeen == (newEarliest ?: currentTimestamp)) {
                    (newEarliest
                        ?: currentTimestamp) - referenceTime > Period.EIGHT_HOURS.timeMillis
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
        return Data.Success(
            finalEntity,
            currentTimestamp
        )
    }
}
