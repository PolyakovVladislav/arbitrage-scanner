package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.api.MexcApi
import dev.poliakov.arbitrage.app.data.api.impl.correctMexcTokenNameIfMistake
import dev.poliakov.arbitrage.app.data.api.impl.reverseCorrectMexcTokenNameIfMistake
import dev.poliakov.arbitrage.app.data.api.models.mexc.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcContractListResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcFundingHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcFundingRateResponse
import dev.poliakov.arbitrage.app.data.api.models.mexc.MexcTickersResponse
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingCacheDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.FundingCacheEntity
import dev.poliakov.arbitrage.app.data.dataSource.MexcDataSource
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.CachedRequestController
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.RequestController
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFutureFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFuturePriceData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcHistoryPageData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcKLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.toMexcString
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.Order
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.replacingFirstMatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.min

class MexcDataSourceImpl(
    private val api: MexcApi,
    private val fundingsHistoryDao: FundingsHistoryDao,
    private val fundingCacheDao: FundingCacheDao
) : MexcDataSource {

    private val tag = "MexcDataSourceImpl"
    private val exchangeName = ExchangeName.Mexc.name
    private val tickerDataRequestController by lazy {
        CachedRequestController<MexcTickersResponse>(
            context = "MexcTicker",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2000,
                    maxRequestsPerPeriod = 20
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50
        )
    }

    private val contractInformationRequestController by lazy {
        RequestController<MexcContractListResponse>(
            context = "MexcContract",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 5000,
                    maxRequestsPerPeriod = 1
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50
        )
    }

    private val fundingRateRequestController by lazy {
        RequestController<MexcFundingRateResponse>(
            context = "MexcFundingRate",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2000,
                    maxRequestsPerPeriod = 20
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50
        )
    }

    private val kLineRequestController by lazy {
        RequestController<KlineResponse>(
            context = "MexcKline",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2000,
                    maxRequestsPerPeriod = 20
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50
        )
    }

    private val fundingHistoryRequestController by lazy {
        RequestController<MexcFundingHistoryResponse>(
            context = "MexcFundingHistory",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2000,
                    maxRequestsPerPeriod = 20
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 500
        )
    }


    private val tickerMutex = Mutex()
    private val contractMutex = Mutex()
    private val fetchFundingsMutex = Mutex()
    private val fetchFundingMutex = Mutex()

    override var apiMistakes: List<Pair<String, String>> = emptyList()
    private val futurePriceMutableState: MutableStateFlow<Data<List<Data<MexcFuturePriceData>>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    private val futureFundingMutableState: MutableStateFlow<Data<List<Data<MexcFutureFundingData>>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    override val futurePriceState: StateFlow<Data<List<Data<MexcFuturePriceData>>>> =
        futurePriceMutableState.asStateFlow()
    override val futureFundingState: StateFlow<Data<List<Data<MexcFutureFundingData>>>> =
        futureFundingMutableState.asStateFlow()

    override val futuresLimitDataState: MutableStateFlow<Data<List<Data<MexcFutureLimitData>>>> =
        MutableStateFlow(
            Data.NotInitialized
        )

    override suspend fun fetchPricesAndFundings() {
        tickerMutex.withLock {
            try {
                val result = mutableListOf<Data<MexcFuturePriceData>>()
                val contractData = tickerDataRequestController.execute {
                    api.getTickers()
                }
                if (contractData.success.not()) {
                    throw Exception("Mexc: Error getting market data")
                }
                contractData
                    .data
                    .filter { mexcTickerData ->
                        mexcTickerData.symbol.contains("USDT") && mexcTickerData.amount24 > 0
                    }
                    .forEach { mexcTickerData ->
                        try {
                            result.add(
                                Data.Success(
                                    MexcFuturePriceData(
                                        token = mexcTickerData.symbol
                                            .removeSuffix("_USDT")
                                            .correctMexcTokenNameIfMistake(apiMistakes),
                                        lowestAsk = mexcTickerData.ask1,
                                        highestBid = mexcTickerData.bid1,
                                        amountTrade24 = mexcTickerData.amount24,
                                        fundingFee = mexcTickerData.fundingRate!!
                                    ),
                                    mexcTickerData.timestamp
                                )
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            logError(
                                tag,
                                mexcTickerData.symbol
                                    .removeSuffix("_USDT")
                                    .correctMexcTokenNameIfMistake(apiMistakes),
                                e
                            )
                            result.add(
                                Data.Error(e)
                            )
                        }
                    }
                futurePriceMutableState.value = Data.Success(
                    result,
                    result.firstOrNull()?.extractTimestamp() ?: getCurrentTimestamp()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logError(tag, e)
                futurePriceMutableState.value = Data.Error(e)
            }
        }
    }

    override suspend fun fetchContractDetails() {
        contractMutex.withLock {
            coroutineScope {
                try {
                    val contractsResponseDeferred = async {
                        contractInformationRequestController.execute {
                            api.getContractInformation()
                        }
                    }
                    val tickersResponseDeferred = async {
                        tickerDataRequestController.execute(60_000) {
                            api.getTickers()
                        }
                    }

                    val response = contractsResponseDeferred.await()
                    if (response.success && response.data.isNotEmpty()) {
                        val timestamp = getCurrentTimestamp()
                        val tickers = tickersResponseDeferred.await().data
                        val tickerBySymbol =
                            HashMap<String, MexcTickersResponse.MexcTickerData>(tickers.size)
                        val tickerByToken =
                            HashMap<String, MexcTickersResponse.MexcTickerData>(tickers.size)
                        tickers.forEach { ticker ->
                            if (tickerBySymbol.containsKey(ticker.symbol).not()) {
                                tickerBySymbol[ticker.symbol] = ticker
                            }
                            val token = ticker.symbol.removeSuffix("_USDT")
                            if (tickerByToken.containsKey(token).not()) {
                                tickerByToken[token] = ticker
                            }
                        }
                        val result: List<Data<MexcFutureLimitData>> = response
                            .data
                            .filter { futureLimitData ->
                                futureLimitData.symbol != null &&
                                        tickerBySymbol[futureLimitData.symbol]?.indexPrice != null &&
                                        futureLimitData.contractSize != null && futureLimitData.maxVol != null
                            }
                            .map { data ->
                                try {
                                    val token = data
                                        .symbol!!
                                        .removeSuffix("_USDT")
                                    val price = tickerByToken[token]?.indexPrice
                                    val limits = data.maxVol!! * data.contractSize!! * price!!
                                    Data.Success(
                                        MexcFutureLimitData(
                                            token = token.correctMexcTokenNameIfMistake(apiMistakes),
                                            limitShort = limits,
                                            limitLong = limits
                                        ),
                                        timestamp
                                    )
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    logError(
                                        tag,
                                        data.symbol
                                            ?.removeSuffix("_USDT")
                                            ?.correctMexcTokenNameIfMistake(apiMistakes)
                                            ?: "Unknown",
                                        e
                                    )
                                    Data.Error(e)
                                }
                            }
                        futuresLimitDataState.value = Data.Success(
                            result,
                            timestamp
                        )
                    } else {
                        throw Exception("Mexc: Error getting contract information")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logError(tag, e)
                    futuresLimitDataState.value = Data.Error(e)
                }
            }
        }
    }

    override suspend fun fetchFundings(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>,
    ) {
        fetchFundingsMutex.withLock {
            try {
                val currentTimestamp = getCurrentTimestamp()
                val tickersData =
                    if (tickerDataRequestController.cache?.success == true || tickerDataRequestController.cache?.data.isNullOrEmpty()
                            .not()
                    ) {
                        tickerDataRequestController.execute(60_000) {
                            api.getTickers()
                        }
                    } else {
                        tickerDataRequestController.execute {
                            api.getTickers()
                        }
                    }
                if (tickersData.success.not()) {
                    throw Exception("Mexc: Error getting ticker data")
                }
                val priorityTokensCorrected =
                    priorityTokens.map { it.reverseCorrectMexcTokenNameIfMistake(apiMistakes) }
                val priorityTokenSet = priorityTokensCorrected.toHashSet()
                val tokens = tickersData
                    .data
                    .filter { it.lastPrice > 0 }
                    .filter { it.symbol.contains("USDT") }
                    .map { it.symbol.removeSuffix("_USDT") }
                    .filter { it !in priorityTokenSet }

                val fundingsList = mutableListOf<Data<MexcFutureFundingData>>()
                if (useCacheAllowedAndUpdateAge > 0) {
                    fundingsList.addAll(
                        fundingCacheDao
                            .getByExchange(exchangeName)
                            .flowOn(Dispatchers.IO)
                            .first()
                            .filter { cachedFundingItem ->
                                currentTimestamp <= cachedFundingItem.timestamp + useCacheAllowedAndUpdateAge
                            }
                            .map { cachedFundingItem ->
                                val dataItem =
                                    MexcFutureFundingData(
                                        token = cachedFundingItem.token.correctMexcTokenNameIfMistake(
                                            apiMistakes
                                        ),
                                        fundingFee = cachedFundingItem.fundingRate,
                                        fundingClock = cachedFundingItem.nextSettleTime,
                                        fundingTimeRate = cachedFundingItem.fundingCycle
                                    )

                                if (currentTimestamp - cachedFundingItem.timestamp in useCacheAllowedAge..useCacheAllowedAndUpdateAge) {
                                    Data.Loading(
                                        dataItem,
                                        cachedFundingItem.timestamp
                                    )
                                } else {
                                    Data.Success(
                                        dataItem,
                                        cachedFundingItem.timestamp
                                    )
                                }
                            }
                    )
                }
                futureFundingMutableState.value = Data.Loading(
                    fundingsList,
                    getCurrentTimestamp()
                )

                val fundingByToken = HashMap<String, Data<MexcFutureFundingData>>(fundingsList.size)
                fundingsList.forEach { funding ->
                    val token = funding.getOrNull()?.token ?: return@forEach
                    if (fundingByToken.containsKey(token).not()) {
                        fundingByToken[token] = funding
                    }
                }

                val outdatedTokens = if (useCacheAllowedAndUpdateAge > 0) {
                    tokens.filter { token ->
                        val cachedToken = fundingByToken[token]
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

                (priorityTokensCorrected + outdatedTokens)
                    .forEach { token ->
                        fetchFunding(
                            token,
                            0
                        )
                    }
                futureFundingMutableState.value = Data.Success(
                    fundingsList,
                    getCurrentTimestamp()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logError(tag, e)
                futureFundingMutableState.value = Data.Error(e)
            }
        }
    }

    override suspend fun fetchFunding(token: String, useCacheAllowedAge: Long) {
        fetchFundingMutex.withLock {
            try {
                val reverseCorrectedToken = token.reverseCorrectMexcTokenNameIfMistake(apiMistakes)
                val cachedToken = if (useCacheAllowedAge > 0) {
                    fundingCacheDao
                        .getByExchange(exchangeName)
                        .flowOn(Dispatchers.IO)
                        .first()
                        .filter { cachedFundingItem ->
                            cachedFundingItem.token == reverseCorrectedToken &&
                                    getCurrentTimestamp() <= cachedFundingItem.timestamp + useCacheAllowedAge
                        }
                        .map { cachedFundingItem ->
                            Data.Success(
                                MexcFutureFundingData(
                                    token = token,
                                    fundingFee = cachedFundingItem.fundingRate,
                                    fundingClock = cachedFundingItem.nextSettleTime,
                                    fundingTimeRate = cachedFundingItem.fundingCycle
                                ),
                                cachedFundingItem.timestamp
                            )
                        }.firstOrNull()
                } else {
                    null
                }

                val data = if (cachedToken != null) {
                    cachedToken
                } else {
                    val fundingRateResponse = fundingRateRequestController.execute {
                        val response = api.getFundingRates(reverseCorrectedToken)
                        response
                    }

                    if (fundingRateResponse.data != null) {
                        fundingCacheDao.insert(
                            FundingCacheEntity(
                                token = reverseCorrectedToken,
                                exchangeName = exchangeName,
                                fundingRate = fundingRateResponse.data.fundingRate,
                                fundingCycle = fundingRateResponse.data.collectCycle * 3600000L,
                                nextSettleTime = fundingRateResponse.data.nextSettleTime,
                                timestamp = getCurrentTimestamp()
                            )
                        )
                    }

                    if (fundingRateResponse.success && fundingRateResponse.data != null) {
                        val fundingRateData = fundingRateResponse.data
                        Data.Success(
                            MexcFutureFundingData(
                                token = token,
                                fundingFee = fundingRateData.fundingRate,
                                fundingClock = fundingRateData.nextSettleTime,
                                fundingTimeRate = fundingRateData.collectCycle * 3600000L
                            ),
                            fundingRateData.timestamp
                        )
                    } else {
                        throw Exception("Mexc: Error getting funding rate: $token, ${fundingRateResponse.message}")
                    }
                }

                when (val oldResult = futureFundingMutableState.value) {
                    is Data.Error -> futureFundingMutableState.value = Data.Success(
                        listOf(data),
                        getCurrentTimestamp()
                    )

                    is Data.Loading -> {
                        futureFundingMutableState.value = Data.Loading(
                            oldResult.data.replacingFirstMatch(data) { it.getOrNull()?.token == token },
                            oldResult.timestamp
                        )
                    }

                    Data.NotInitialized -> futureFundingMutableState.value = Data.Success(
                        listOf(data),
                        getCurrentTimestamp()
                    )

                    is Data.Success -> {
                        futureFundingMutableState.value = Data.Success(
                            oldResult.data.replacingFirstMatch(data) { it.getOrNull()?.token == token },
                            oldResult.timestamp
                        )
                    }
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logError(tag, token, e)
            }
        }
    }

    override suspend fun getFuturesOrderBookFlow(
        token: String
    ): Flow<OrderBookSnapshot> {
        return flow {
            emit(OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))

            var previousEmit = OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp())
            api.getFuturesOrderBookTicker(
                contract = token.reverseCorrectMexcTokenNameIfMistake(apiMistakes)
                    .uppercase() + "_USDT",
                limit = 5,
                pingToCheckWebSocketInterval = 2000
            ).map { response ->
                if (response.channel == "pong") {
                    return@map when (previousEmit.status) {
                        LoadStatus.SUCCESS -> {
                            OrderBookSnapshot(
                                LoadStatus.SUCCESS,
                                response.ts,
                                orderBook = previousEmit.orderBook!!
                            )
                        }

                        else -> throw IllegalStateException("Previous emit is not success")
                    }
                }
                if (response.data == null) {
                    return@map OrderBookSnapshot(
                        LoadStatus.ERROR,
                        getCurrentTimestamp(),
                        Exception("Error fetching Mexc order book")
                    )
                }
                val result = OrderBookSnapshot(
                    LoadStatus.SUCCESS,
                    response.ts,
                    orderBook = OrderBook(
                        asks = response.data.asks.map { order ->
                            Order(
                                price = order.first(),
                                quantity = order[1]
                            )
                        },
                        bids = response.data.bids.map { order ->
                            Order(
                                price = order.first(),
                                quantity = order[1]
                            )
                        }
                    )
                )
                previousEmit = result
                return@map result
            }.collect { emit(it) }
        }
    }

    override suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        startTime: Long?,
        endTime: Long?
    ): Data<List<MexcKLineData>> {
        try {
            val reverseCorrectedToken = token.reverseCorrectMexcTokenNameIfMistake(apiMistakes)
            val response = kLineRequestController.execute(
                callContext = "MexcKline/$token"
            ) {
                api.getKLines(
                    symbol = reverseCorrectedToken.uppercase() + "_USDT",
                    interval = interval.toMexcString(),
                    start = startTime?.div(1000),
                    end = endTime?.div(1000)
                )
            }
            return if (response.success.not()) {
                val exception = Exception(
                    "Error fetching LBank kline data. HTTP code = "
                            + response.code + ", message = " + response.message
                )
                logError(tag, reverseCorrectedToken, exception)
                Data.Error(exception)
            } else {
                val data = response.data!!.open.mapIndexed { i, data ->
                    MexcKLineData(
                        openPrice = data,
                        beginTime = response.data.time[i] * 1000
                    )
                }.sortedBy { it.beginTime }
                Data.Success(data, getCurrentTimestamp())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(tag, token, e)
            return Data.Error(e)
        }
    }

    override suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        pageNum: Int,
        pageSize: Int
    ): Data<MexcHistoryPageData> {
        try {
            val reverseCorrectedToken = token.reverseCorrectMexcTokenNameIfMistake(apiMistakes)
            val response = fundingHistoryRequestController.execute(
                callContext = "MexcFundingHistory/$token"
            ) {
                api.getFundingHistoryData(
                    symbol = "${reverseCorrectedToken}_USDT",
                    pageNum = pageNum,
                    pageSize = pageSize
                )
            }

            if (response.success.not()) {
                throw Exception("Mexc: Error getting funding history data")
            }

            val responseData = response.data!!
            val responseList = responseData.resultList.sortedByDescending { it.settleTime }
            val fundingItems = responseList.mapIndexed { i, fundingItemResponse ->
                if (i != responseList.lastIndex) {
                    FundingHistory.Funding(
                        cycle = (fundingItemResponse.settleTime - responseList[i + 1].settleTime),
                        rate = fundingItemResponse.fundingRate,
                        settleTime = fundingItemResponse.settleTime
                    )
                } else {
                    if (responseList.size == 1) {
                        val tokenFutureData =
                            futureFundingState.value.getOrNull()
                                ?.find { it.getOrNull()?.token == token }
                        if (tokenFutureData?.getOrNull() != null && tokenFutureData.getOrNull()?.fundingTimeRate != null) {
                            FundingHistory.Funding(
                                cycle = tokenFutureData.getOrNull()?.fundingTimeRate!!,
                                rate = fundingItemResponse.fundingRate,
                                settleTime = fundingItemResponse.settleTime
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

            val earliestSettleTimeSeen: Long?
            val isEarliestSettleTimeInitial: Boolean
            if (storedMeta == null) {
                earliestSettleTimeSeen = fundingItems.minByOrNull { it.settleTime }?.settleTime
                isEarliestSettleTimeInitial = responseData.currentPage == responseData.totalPage
            } else {
                val storedEarliestSettleTimeSeen = storedMeta.earliestSettleTimeSeen
                val storedIsEarliestSettleTimeInitial = storedMeta.isEarliestSettleTimeInitial
                val newEarliest = fundingItems.minBy { it.settleTime }.settleTime

                earliestSettleTimeSeen = min(
                    newEarliest,
                    storedEarliestSettleTimeSeen ?: Long.MAX_VALUE
                )
                isEarliestSettleTimeInitial =
                    if (earliestSettleTimeSeen == newEarliest) {
                        responseData.currentPage == responseData.totalPage
                    } else {
                        storedIsEarliestSettleTimeInitial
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
            val result = MexcHistoryPageData(
                pageSize = responseData.pageSize,
                totalCount = responseData.totalCount,
                totalPage = responseData.totalPage,
                currentPage = responseData.currentPage,
                list = responseData.resultList.map { fundingResponse ->
                    FundingHistory.Funding(
                        cycle = fundingResponse.collectCycle * 3600000L,
                        rate = fundingResponse.fundingRate,
                        settleTime = fundingResponse.settleTime
                    )
                }
            )
            return Data.Success(result, getCurrentTimestamp())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logError(tag, token, e)
            return Data.Error(e)
        }
    }

    override suspend fun cleanOldFundingsHistoryData(allowedAge: Long) {
        val cutoff = getCurrentTimestamp() - allowedAge
        fundingsHistoryDao.deleteOldItemsForExchange(exchangeName, cutoff)
        fundingsHistoryDao.deleteMetaWithNoItems()
    }

    override suspend fun cleanOldFundingsData(allowedAge: Long) {
        val entities =
            withContext(Dispatchers.IO) { fundingCacheDao.getByExchange(exchangeName).first() }
        val currentTimestamp = getCurrentTimestamp()
        val outdatedIds =
            entities.filter { entity -> currentTimestamp - entity.timestamp > allowedAge }
                .map { it.id }
        withContext(Dispatchers.IO) { fundingCacheDao.deleteByIds(outdatedIds) }
    }
}
