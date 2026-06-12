package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.api.GateApi
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataSource.GateDataSource
import dev.poliakov.arbitrage.app.data.dataSource.impl.requestController.RequestController
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.gate.GateFutureData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.gate.KLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.toGateString
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.Order
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBook
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import io.gate.gateapi.ApiResponse
import io.gate.gateapi.models.Contract
import io.gate.gateapi.models.FundingRateRecord
import io.gate.gateapi.models.FuturesCandlestick
import io.gate.gateapi.models.FuturesTicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.min

class GateDataSourceImpl(
    private val api: GateApi,
    private val fundingsHistoryDao: FundingsHistoryDao,
    scope: CoroutineScope
) : GateDataSource {

    private val tag = "GateDataSourceImpl"
    private val EIGHT_HOURS = 8 * 60 * 60 * 1000L
    private val exchangeName = ExchangeNameData.Gate.name

    private val contractDataRequestController by lazy {
        RequestController<List<Contract>>(
            context = "GateContract",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 10_000,
                    maxRequestsPerPeriod = 200
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50
        )
    }

    private val tickerDataRequestController by lazy {
        RequestController<List<FuturesTicker>>(
            context = "GateTicker",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 10_000,
                    maxRequestsPerPeriod = 200
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50
        )
    }

    private val kLineRequestController by lazy {
        RequestController<ApiResponse<List<FuturesCandlestick>>>(
            context = "GateKline",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 10_000,
                    maxRequestsPerPeriod = 200
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 50
        )
    }

    private val fundingHistoryDataRequestController by lazy {
        RequestController<List<FundingRateRecord>>(
            context = "GateFundingHistory",
            requestLimits = listOf(
                RequestController.RequestLimit(
                    period = 10_000,
                    maxRequestsPerPeriod = 200
                )
            ),
            requestTimeout = 10_000,
            throttleTime = 500
        )
    }


    private val contractsDataMutex = Mutex()

    private val futuresMutableState: MutableStateFlow<Data<List<Data<GateFutureData>>>> =
        MutableStateFlow(
            Data.NotInitialized
        )
    override val futuresState: StateFlow<Data<List<Data<GateFutureData>>>> =
        futuresMutableState.asStateFlow()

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

    override suspend fun getFuturesOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        return flow {
            emit(OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))

            api.getFuturesAskBidTicker(
                settle = "usdt",
                contract = token.uppercase() + "_USDT",
                level = limit,
                interval = 0
            ).map { response ->
                if (response.result.asks == null || response.result.bids == null) {
                    if (response.event == "subscribe") {
                        return@map OrderBookSnapshot(LoadStatus.LOADING, getCurrentTimestamp())
                    } else {
                        return@map OrderBookSnapshot(
                            LoadStatus.ERROR,
                            getCurrentTimestamp(),
                            Exception("Gate API returned null asks/bids")
                        )
                    }
                }
                OrderBookSnapshot(
                    LoadStatus.SUCCESS,
                    response.result.t!!,
                    orderBook = OrderBook(
                        asks = response.result.asks.map { order ->
                            Order(
                                price = order.p,
                                quantity = order.s.toDouble()
                            )
                        },
                        bids = response.result.bids.map { order ->
                            Order(
                                price = order.p,
                                quantity = order.s.toDouble()
                            )
                        }
                    )
                )
            }.collect { emit(it) }
        }
    }

    override suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        startTime: Long?,
        endTime: Long?
    ): Data<List<KLineData>> {
        try {
            val response = kLineRequestController.execute(
                callContext = "GateKline/$token"
            ) {
                api.getKLineData(
                    settle = "usdt",
                    contract = token + "_USDT",
                    interval = interval.toGateString(),
                    start = startTime?.div(1000),
                    end = endTime?.div(1000),
                )
            }
            return if (response.statusCode != 200) {
                val exception = Exception(
                    "Error fetching Gate kline data. HTTP code = "
                            + response.statusCode + ", message = " + response.data
                )
                logError(tag, token, exception)
                Data.Error(exception)
            } else {
                val data = response.data.map { data ->
                    KLineData(
                        openPrice = data.o!!.toDouble(),
                        beginTime = data.t!!.toLong() * 1000L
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
        limit: Int
    ): Data<FundingHistory> {
        try {
            val response = fundingHistoryDataRequestController.execute(
                callContext = "GateFundingHistory/$token"
            ) {
                api.getFuturesFundingRateHistoryData(
                    settle = "usdt",
                    contract = token + "_USDT",
                    limit = limit,
                    from = startTime,
                    to = endTime
                )
            }
            val fundingItems = response.sortedByDescending { it.t }
                .mapIndexed { i, fundingItemResponse ->
                    if (i != response.lastIndex) {
                        FundingHistory.Funding(
                            cycle = (fundingItemResponse.t!! - response[i + 1].t!!) * 1000L, //Convert to milliseconds
                            rate = fundingItemResponse.r!!.toFloat(),
                            settleTime = fundingItemResponse.t!! * 1000 //Convert to milliseconds
                        )
                    } else {
                        if (response.size == 1) {
                            val tokenFutureData = futuresState.value.getOrNull()
                                ?.find { it.getOrNull()?.token == token }
                            if (tokenFutureData?.getOrNull() != null && tokenFutureData.getOrNull()?.fundingTimeRate != null) {
                                FundingHistory.Funding(
                                    cycle = tokenFutureData.getOrNull()?.fundingTimeRate!!,
                                    rate = fundingItemResponse.r!!.toFloat(),
                                    settleTime = fundingItemResponse.t!! * 1000 //Convert to milliseconds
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

            return Data.Success(
                finalEntity,
                currentTimestamp
            )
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

    private suspend fun fetchContractTrendData(): List<Data<GateFutureData>> {
        return withContext(Dispatchers.Default) {
            val futureDataResponseDeferred = async {
                contractDataRequestController.executeSafe(
                    onError = { logError(tag, it); return@executeSafe null }
                ) {
                    api.getFuturesContractsData(
                        "usdt",
                        null,
                        null
                    )
                }
            }
            val tickerListResponseDeferred = async {
                tickerDataRequestController.executeSafe(
                    onError = { logError(tag, it); return@executeSafe null }
                ) {
                    api.getTickerData("usdt")
                }
            }
            val timestamp = getCurrentTimestamp()
            val tickerList = tickerListResponseDeferred.await()
                ?: throw Exception("Gate: error fetching futures tickers data")
            val tickerByContract = HashMap<String, FuturesTicker>(tickerList.size)
            tickerList.forEach { ticker ->
                val contract = ticker.contract ?: return@forEach
                if (tickerByContract.containsKey(contract).not()) {
                    tickerByContract[contract] = ticker
                }
            }
            val result = mutableListOf<Data<GateFutureData>>()
            (futureDataResponseDeferred.await()
                ?: throw Exception("Gate: Error fetching futures contract data"))
                .filter { contract -> contract.inDelisting != true && contract.tradeSize != null && contract.tradeSize!! > 0 }
                .forEach { contract ->
                    result.add(
                        try {
                            val contractName = contract.name!!
                            val ticker = tickerByContract[contractName]!!
                            Data.Success(
                                GateFutureData(
                                    token = contractName.removeSuffix("_USDT").uppercase(),
                                    lowestAsk = ticker.lowestAsk!!.toDouble(),
                                    highestBid = ticker.highestBid!!.toDouble(),
                                    amountTrade24 = ticker.volume24hSettle!!.toDouble(),
                                    fundingFee = contract.fundingRate!!.toFloat(),
                                    fundingClock = contract.fundingNextApply!!.toLong() * 1000L,
                                    fundingTimeRate = contract.fundingInterval!! * 1000L
                                ),
                                timestamp
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            logError(tag, contract.name!!.removeSuffix("_USDT").uppercase(), e)
                            Data.Error(e)
                        }
                    )
                }
            return@withContext result
        }
    }
}
