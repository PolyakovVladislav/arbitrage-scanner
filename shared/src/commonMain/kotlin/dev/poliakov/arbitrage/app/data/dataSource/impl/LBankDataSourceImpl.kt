package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.api.LBankApi
import dev.poliakov.arbitrage.app.data.api.impl.correctLbankTokenNameIfMistake
import dev.poliakov.arbitrage.app.data.api.impl.reverseCorrectLbankTokenNameIfMistake
import dev.poliakov.arbitrage.app.data.api.models.lbank.ContractInformationResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.FundingHistoryResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.InstrumentResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.KlineResponse
import dev.poliakov.arbitrage.app.data.api.models.lbank.LBankFuturesMarketDataResponse
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.LimitsCacheDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.LimitsCacheEntity
import dev.poliakov.arbitrage.app.data.dataSource.LBankDataSource
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.CachedRequestController
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.RequestController
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LBankFutureData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LBankKLineData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LbankFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LbankHistoryPageData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.toLBankString
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.Order
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.replacingFirstMatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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

class LBankDataSourceImpl(
    private val api: LBankApi,
    private val fundingsHistoryDao: FundingsHistoryDao,
    private val limitsCacheDao: LimitsCacheDao,
    scope: CoroutineScope
) : LBankDataSource {

    private val tag = "LBankDataSourceImpl"
    private val exchangeName = ExchangeNameData.LBank.name

    private val contractMarketDataRequestController by lazy {
        RequestController<LBankFuturesMarketDataResponse>(
            context = "LBankContractMarket",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2000,
                    maxRequestsPerPeriod = 20
                )
            ),
            requestTimeout = 10000,
            throttleTime = 50
        )
    }

    private val contractInformationRequestController by lazy {
        CachedRequestController<ContractInformationResponse>(
            context = "LBankContractInfo",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 2000,
                    maxRequestsPerPeriod = 20
                )
            ),
            requestTimeout = 10000,
            throttleTime = 50
        )
    }

    private val kLineRequestController by lazy {
        RequestController<KlineResponse>(
            context = "LBankKline",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 1000,
                    maxRequestsPerPeriod = 10
                )
            ),
            requestTimeout = 10000,
            throttleTime = 50
        )
    }

    private val fundingHistoryRequestController by lazy {
        RequestController<FundingHistoryResponse>(
            context = "LBankFundingHistory",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 400,
                    maxRequestsPerPeriod = 1
                )
            ),
            requestTimeout = 10000,
            throttleTime = 500
        )
    }

    private val instrumentRequestController by lazy {
        RequestController<InstrumentResponse>(
            context = "LBankInstrument",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 500,
                    maxRequestsPerPeriod = 1
                )
            ),
            requestTimeout = 10000,
            throttleTime = 100
        )
    }


    private val contractsDataMutex = Mutex()
    private val allLimitsFetchDataMutex = Mutex()
    private val limitsFetchDataMutex = Mutex()

    override var apiMistakes: List<Pair<String, String>> = emptyList()

    private val futuresMutableState: MutableStateFlow<Data<List<Data<LBankFutureData>>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    override val futuresState: StateFlow<Data<List<Data<LBankFutureData>>>> =
        futuresMutableState.asStateFlow()
    private val futuresLimitsMutableState: MutableStateFlow<Data<List<Data<LbankFutureLimitData>>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    override val futuresLimitsState: StateFlow<Data<List<Data<LbankFutureLimitData>>>> =
        futuresLimitsMutableState

    override suspend fun fetchExchangeRates() {
        contractsDataMutex.withLock {
            try {
                val data = fetchContractTrendData()
                futuresMutableState.value =
                    Data.Success(
                        data,
                        data.firstOrNull()?.extractTimestamp() ?: getCurrentTimestamp()
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logError(tag, e)
                futuresMutableState.value = Data.Error(e)
            }
        }
    }

    override suspend fun fetchAllLimits(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>,
    ) {
        allLimitsFetchDataMutex.withLock {
            try {
                val currentTimestamp = getCurrentTimestamp()
                val priorityTokenSet = priorityTokens.toHashSet()
                val tokens = contractMarketDataRequestController
                    .execute { api.getFuturesMarketData() }
                    .data
                    .filter { (it.turnover ?: 0.0) > 0.0 }
                    .map {
                        it.symbol.removeSuffix("USDT").correctLbankTokenNameIfMistake(apiMistakes)
                    }
                    .filterNot { token -> token in priorityTokenSet }

                val cachedLimits = mutableListOf<Data<LbankFutureLimitData>>()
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
                                val dataItem = LbankFutureLimitData(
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
                    futuresLimitsMutableState.value = Data.Loading(
                        cachedLimits,
                        currentTimestamp
                    )
                }

                val cachedLimitsByToken = HashMap<String, Data<LbankFutureLimitData>>(cachedLimits.size)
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
                    fetchLimits(token, 0)
                }

                futuresLimitsMutableState.value = Data.Success(
                    futuresLimitsMutableState.value.getOrNull() ?: throw Exception(
                        IllegalStateException("Futures limits value is null")
                    ),
                    getCurrentTimestamp()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logError(tag, e)
                futuresLimitsMutableState.value = Data.Error(e)
            }
        }
    }

    override suspend fun fetchLimits(token: String, useCacheAllowedAge: Long) {
        limitsFetchDataMutex.withLock {
            try {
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
                                LbankFutureLimitData(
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
                    val response = instrumentRequestController.execute(
                        callContext = "LBankInstrument/$token"
                    ) {
                        api.getInstrument(token.reverseCorrectLbankTokenNameIfMistake(apiMistakes) + "USDT")
                    }
                    if (response.success && response.dataWrapper != null) {
                        withContext(Dispatchers.IO) {
                            limitsCacheDao.insert(
                                LimitsCacheEntity(
                                    token = token,
                                    exchangeName = exchangeName,
                                    limitLong = response.dataWrapper.longLastAmount.toDouble(),
                                    limitShort = response.dataWrapper.shortLastAmount.toDouble(),
                                    timestamp = getCurrentTimestamp()
                                )
                            )
                        }

                        Data.Success(
                            LbankFutureLimitData(
                                token = token,
                                limitLong = response.dataWrapper.longLastAmount.toDouble(),
                                limitShort = response.dataWrapper.shortLastAmount.toDouble()
                            ),
                            getCurrentTimestamp()
                        )
                    } else {
                        throw Exception("LBank API Error fetching limits: ${response.msg} for token $token")
                    }
                }

                when (val oldResult = futuresLimitsMutableState.value) {
                    is Data.Error -> futuresLimitsMutableState.value = Data.Success(
                        listOf(data),
                        getCurrentTimestamp()
                    )

                    is Data.Loading -> {
                        futuresLimitsMutableState.value = Data.Loading(
                            oldResult.data.replacingFirstMatch(data) { it.getOrNull()?.token == token },
                            oldResult.timestamp
                        )
                    }

                    Data.NotInitialized -> futuresLimitsMutableState.value = Data.Success(
                        listOf(data),
                        getCurrentTimestamp()
                    )

                    is Data.Success -> {
                        futuresLimitsMutableState.value = Data.Success(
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

    override suspend fun getFuturesOrderBookFlow(token: String): Flow<OrderBookSnapshot> {
        return flow {
            emit(OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))
            val reverseCorrectedToken = token.reverseCorrectLbankTokenNameIfMistake(apiMistakes)

            val priceTick =
                contractInformationRequestController.execute(60_000) { api.getFuturesContractInformation() }
                    .data
                    .find { it.symbol.removeSuffix("USDT") == reverseCorrectedToken }
                    ?.priceTick
                    ?: run {
                        contractInformationRequestController.execute { api.getFuturesContractInformation() }
                            .data
                            .find { it.symbol.removeSuffix("USDT") == reverseCorrectedToken }
                            ?.priceTick
                            ?: throw Exception("Price tick not found")
                    }

            var previousEmit = OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp())

            api.getFutureAskBidTicker(
                symbol = reverseCorrectedToken,
                priceTick = priceTick,
                pingToCheckWebSocketInterval = 1_000
            ).map { response ->
                if (response.z == 18) {
                    return@map when (previousEmit.status) {
                        LoadStatus.SUCCESS -> {
                            OrderBookSnapshot(
                                LoadStatus.SUCCESS,
                                response.w,
                                orderBook = previousEmit.orderBook!!
                            )
                        }

                        else -> throw IllegalStateException("Previous emit is not success")
                    }
                }
                if (response.b == null || response.s == null) {
                    return@map OrderBookSnapshot(
                        LoadStatus.ERROR,
                        getCurrentTimestamp(),
                        Exception("Invalid order-book structure")
                    )
                }

                val bids: List<Order> = response.b
                    .mapNotNull { row ->
                        val price = row.getOrNull(0)?.toDoubleOrNull()
                        val qty = row.getOrNull(1)?.toDoubleOrNull()
                        if (price != null && qty != null) Order(price, qty) else null
                    }
                    .sortedByDescending { it.price }

                val asks: List<Order> = response.s
                    .mapNotNull { row ->
                        val price = row.getOrNull(0)?.toDoubleOrNull()
                        val qty = row.getOrNull(1)?.toDoubleOrNull()
                        if (price != null && qty != null) Order(price, qty) else null
                    }
                    .sortedBy { it.price }

                val result = OrderBookSnapshot(
                    LoadStatus.SUCCESS,
                    response.w,
                    orderBook = OrderBook(
                        asks = asks,
                        bids = bids
                    )
                )
                previousEmit = result
                result
            }
                .collect {
                    emit(it)
                }
        }
    }

    override suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        startTime: Long?
    ): Data<List<LBankKLineData>> {
        try {

            val response = kLineRequestController.execute(
                callContext = "LBankKline/$token"
            ) {
                api.getKLines(
                    instrumentID = token.reverseCorrectLbankTokenNameIfMistake(apiMistakes)
                        .uppercase() + "USDT",
                    startDatetime = startTime?.div(1000),
                    exchangeID = "Exchange",
                    count = 1000,
                    type = interval.toLBankString()
                )
            }
            return if (response.success.not()) {
                val exception = Exception(
                    "Error fetching LBank kline data. HTTP code = "
                            + response.status + ", message = " + response.msg
                )
                logError(tag, token, exception)
                Data.Error(exception)
            } else {
                val data = response.dataWrapper.map { data ->
                    LBankKLineData(
                        openPrice = data.openPrice.toDouble(),
                        beginTime = data.beginTime * 1000L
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
        startTime: Long,
        endTime: Long,
        pageSize: Int,
        pageNo: Int
    ): Data<LbankHistoryPageData> {
        try {
            val response = fundingHistoryRequestController.execute(
                callContext = "LBankFundingHistory/$token"
            ) {
                api.getFundingHistoryData(
                    symbol = token.reverseCorrectLbankTokenNameIfMistake(apiMistakes) + "USDT",
                    productGroup = "SwapU",
                    startTime = startTime,
                    endTime = endTime,
                    pageSize = pageSize,
                    pageNo = pageNo
                )
            }
            if (response.status != 0) {
                throw Exception(
                    "Error fetching LBank funding history for token $token. HTTP code = "
                            + response.status + ", message = " + response.msg
                )
            }

            val responseList = response.dataWrapper.resultList.sortedByDescending { it.fundingTime }
            val fundingItems = responseList.mapIndexed { i, fundingItemResponse ->
                if (i != responseList.lastIndex) {
                    FundingHistory.Funding(
                        cycle = (fundingItemResponse.fundingTime - responseList[i + 1].fundingTime) * 1000, //Convert to milliseconds
                        rate = fundingItemResponse.fundingRate / 100f,
                        settleTime = fundingItemResponse.fundingTime * 1000 //Convert to milliseconds
                    )
                } else {
                    FundingHistory.Funding(
                        cycle = fundingItemResponse.fundingIntervalHours * 3_600_000L,
                        rate = fundingItemResponse.fundingRate / 100f,
                        settleTime = fundingItemResponse.fundingTime * 1000 //Convert to milliseconds
                    )
                }
            }

            val storedMeta = fundingsHistoryDao.getMeta(exchangeName, token)
            val currentTimestamp = getCurrentTimestamp()
            val newEarliest = fundingItems.minByOrNull { it.settleTime }?.settleTime

            val earliestSettleTimeSeen: Long?
            val isEarliestSettleTimeInitial: Boolean
            if (storedMeta == null) {
                earliestSettleTimeSeen = newEarliest
                isEarliestSettleTimeInitial = response.dataWrapper.hasNext.not()
            } else {
                val storedEarliestSettleTimeSeen = storedMeta.earliestSettleTimeSeen
                val storedIsEarliestSettleTimeInitial = storedMeta.isEarliestSettleTimeInitial

                earliestSettleTimeSeen =
                    if (newEarliest == null && storedEarliestSettleTimeSeen == null) {
                        null
                    } else {
                        min(
                            newEarliest ?: Long.MAX_VALUE,
                            storedEarliestSettleTimeSeen ?: Long.MAX_VALUE
                        )
                    }
                isEarliestSettleTimeInitial =
                    if (storedEarliestSettleTimeSeen != null && storedEarliestSettleTimeSeen == earliestSettleTimeSeen) {
                        storedIsEarliestSettleTimeInitial
                    } else {
                        response.dataWrapper.hasNext.not()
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

            val result = LbankHistoryPageData(
                pageSize = response.dataWrapper.page.pageSize,
                totalCount = response.dataWrapper.totalCount,
                totalPage = response.dataWrapper.totalPages,
                currentPage = response.dataWrapper.page.pageNo,
                list = response.dataWrapper.resultList.map { fundingResponse ->
                    FundingHistory.Funding(
                        cycle = fundingResponse.fundingIntervalHours * 3600000L,
                        rate = fundingResponse.fundingRate,
                        settleTime = fundingResponse.fundingTime * 1000L //convert to milliseconds
                    )
                }
            )

            return Data.Success(result, getCurrentTimestamp())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(tag, token, e)
            return Data.Error(e)
        }
    }

    override suspend fun cleanOldFundingsHistoryData(allowedAge: Long) {
        val cutoff = getCurrentTimestamp() - allowedAge
        fundingsHistoryDao.deleteOldItemsForExchange(exchangeName, cutoff)
        fundingsHistoryDao.deleteMetaWithNoItems()
    }

    private suspend fun fetchContractTrendData(): List<Data<LBankFutureData>> {
        return withContext(Dispatchers.Default) {
            val response = contractMarketDataRequestController.execute {
                api.getFuturesMarketData()
            }
            val timestamp = getCurrentTimestamp()
            if (response.success.not()) {
                throw Exception("LBank API Error: ${response.msg}")
            }
            val result = mutableListOf<Data<LBankFutureData>>()
            response.data
                .filter { marketData ->
                    (marketData.turnover ?: 0.0) > 0.0
                }
                .forEach { marketData ->
                    val token = marketData.symbol.removeSuffix("USDT")
                        .correctLbankTokenNameIfMistake(apiMistakes).uppercase()
                    result.add(
                        try {
                            Data.Success(
                                LBankFutureData(
                                    token = token,
                                    lastPrice = marketData.lastPrice
                                        ?: return@forEach,
                                    amountTrade24 = marketData.turnover
                                        ?: return@forEach,
                                    fundingFee = marketData.fundingRate
                                        ?: return@forEach,
                                    fundingClock = marketData.nextFeeTime,
                                    fundingTimeRate = marketData.positionFeeTime * 1000L
                                ),
                                timestamp
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            logError(tag, token, e)
                            Data.Error(e)
                        }
                    )
                }
            return@withContext result
        }
    }

    override suspend fun cleanOldLimitsData(allowedAge: Long) {
        val entities =
            withContext(Dispatchers.IO) { limitsCacheDao.getByExchange(exchangeName).first() }
        val currentTimestamp = getCurrentTimestamp()
        val outdatedIds =
            entities.filter { entity -> currentTimestamp - entity.timestamp > allowedAge }
                .map { it.id }
        withContext(Dispatchers.IO) { limitsCacheDao.deleteByIds(outdatedIds) }
    }
}
