package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.CacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.LBankDataSource
import dev.poliakov.arbitrage.app.data.dataSource.RemoteConfigDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LBankKLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convert
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges.convertLbankData
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.KLine
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.combineLatestAny
import dev.poliakov.arbitrage.utils.executeSafeWithLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class LBankRepositoryImpl(
    private val lBankDataSource: LBankDataSource,
    private val cacheDataSource: CacheDataSource,
    remoteConfigDataSource: RemoteConfigDataSource,
    scope: CoroutineScope
) : LBankRepository {

    private val tag = "LbankRepositoryImpl"
    private val ONE_HOUR = 60 * 60 * 1000L
    private val EIGHT_HOURS = 8 * 60 * 60 * 1000L

    private val _exchangeFlow = MutableStateFlow<ExchangesSnapshot>(
        ExchangesSnapshot(
            LoadStatus.LOADING,
            0
        )
    )
    override val exchangeFlow: StateFlow<ExchangesSnapshot> = _exchangeFlow

    init {
        scope.launch {
            val fundingHistoryFlow = cacheDataSource
                .fundingHistoryFlow
                .map { list ->
                    list
                        .filter { it.exchangeName == ExchangeName.LBank }
                }

            combineLatestAny(
                lBankDataSource.futuresState,
                fundingHistoryFlow,
                lBankDataSource.futuresLimitsState
            ) { futuresState, fundingHistory, futureLimits ->
                convertLbankData(
                    futuresState,
                    fundingHistory,
                    futureLimits
                )
            }.collect {
                _exchangeFlow.emit(it)
            }
        }

        scope.launch {
            lBankDataSource.apiMistakes = remoteConfigDataSource.getLbankApiMistakes().map {
                it.key to it.value
            }
        }
    }

    override suspend fun fetchPricesAndFundings(): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            lBankDataSource.fetchExchangeRates()
        }
    }

    override suspend fun fetchLimits(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>
    ): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {

            lBankDataSource.fetchAllLimits(
                useCacheAllowedAge,
                useCacheAllowedAndUpdateAge,
                priorityTokens
            )
        }
    }

    override suspend fun fetchLimits(token: String, useCacheAllowedAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            lBankDataSource.fetchLimits(token, useCacheAllowedAge)
        }
    }

    override suspend fun fetchFundingHistory(token: String, historyAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            var isFetchRequired = true
            var fetchesCounter = 0
            val currentTimestamp = getCurrentTimestamp()

            val tokenData = lBankDataSource.futuresState.value.getOrNull()
                ?.find { it.getOrNull()?.token == token }
            val updateRate = if (getCurrentTimestamp() - (tokenData?.extractTimestampOrNull()
                    ?: Long.MAX_VALUE) >= ONE_HOUR
            ) {
                ONE_HOUR
            } else {
                tokenData?.getOrNull()?.fundingTimeRate ?: ONE_HOUR
            }

            val fundingHistoryData = cacheDataSource
                .fundingHistoryFlow
                .first()
                .find { it.token == token && it.exchangeName == ExchangeName.LBank }

            val latestFundingItem = if (fundingHistoryData?.list.isNullOrEmpty().not()) {
                fundingHistoryData.list.maxBy { it.settleTime }
            } else {
                null
            }

            val pageSize: Int
            var pageNo = 1
            val startTime: Long
            val endTime: Long

            var isDataInMiddleMissing = false
            var isEarliestFundingMissing = false

            val list = fundingHistoryData?.list

            if (list.isNullOrEmpty().not()) {
                list.forEachIndexed { index, fundingItem ->
                    if (fundingHistoryData.list.size > index + 1) {
                        if (fundingItem.settleTime != list[index + 1].settleTime + list[index + 1].cycle) {
                            isDataInMiddleMissing = true
                            return@forEachIndexed
                        }
                    }
                }
                val lastItem = list.last()
                if (list.isNotEmpty() && lastItem.settleTime >= getCurrentTimestamp() - historyAge) {
                    if (fundingHistoryData.earliestSettleTimeSeen == null) {
                        isEarliestFundingMissing = true
                    } else if (fundingHistoryData.earliestSettleTimeSeen < lastItem.settleTime) {
                        isEarliestFundingMissing = true
                    } else {
                        if (fundingHistoryData.isEarliestSettleTimeInitial.not()) {
                            isEarliestFundingMissing = true
                        }
                    }
                }
            }

            if (latestFundingItem == null) {
                pageSize = 200
                startTime = currentTimestamp - historyAge - EIGHT_HOURS
                endTime = currentTimestamp
            } else if (isDataInMiddleMissing || isEarliestFundingMissing) {
                pageSize = 200
                startTime = currentTimestamp - historyAge - EIGHT_HOURS
                endTime = currentTimestamp
            } else if (currentTimestamp - latestFundingItem.settleTime >= 259200000L) {
                pageSize = 200
                startTime = currentTimestamp - historyAge - EIGHT_HOURS
                endTime = currentTimestamp
            } else if (latestFundingItem.settleTime + updateRate > currentTimestamp) {
                pageSize = 20
                startTime = currentTimestamp - historyAge - EIGHT_HOURS
                endTime = currentTimestamp
            } else {
                pageSize = 200
                startTime = currentTimestamp - historyAge - EIGHT_HOURS
                endTime = currentTimestamp
            }

            val historyAgeHours = historyAge / 3600000
            while (isFetchRequired) {
                if (fetchesCounter > (historyAgeHours / pageSize) + 1) {
                    throw Exception("Too many fetches of Lbank")
                }
                val lbankPageDataResult = lBankDataSource.fetchAndStoreFundingHistoryData(
                    token = token,
                    startTime = startTime,
                    endTime = endTime,
                    pageSize = pageSize,
                    pageNo = pageNo
                )
                if (lbankPageDataResult.isSuccess) {
                    val lbankPageData = lbankPageDataResult.getOrNull()!!
                    if (lbankPageData.totalPage <= pageNo) {
                        isFetchRequired = false
                    } else {
                        if (lbankPageData.list.isNotEmpty() && lbankPageData.list.minBy { it.settleTime }.settleTime >= getCurrentTimestamp() - historyAge) {
                            pageNo += 1
                        } else {
                            isFetchRequired = false
                        }
                    }
                } else {
                    logError(tag, lbankPageDataResult.extractException())
                    isFetchRequired = false
                }

                fetchesCounter += 1
            }
        }
    }

    override suspend fun cleanOldFundingHistory(allowedAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            lBankDataSource.cleanOldFundingsHistoryData(allowedAge)
        }
    }

    override suspend fun getOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        return lBankDataSource.getFuturesOrderBookFlow(
            token = token,
        )
    }

    override suspend fun getKlineData(
        token: String,
        startTime: Long,
        endTime: Long,
        interval: Interval
    ): DataResult<List<KLine>> {

        suspend fun getKline(
            endTimeForApi: Long,
            interval: IntervalData
        ): DataResult<List<KLine>> {
            return try {
                val data = lBankDataSource.getKlineData(
                    token = token,
                    interval = interval,
                    startTime = endTimeForApi
                )

                fun LBankKLineData.toDomain(): KLine {
                    return KLine(
                        openPrice = openPrice,
                        beginTime = beginTime
                    )
                }

                when (data) {
                    is Data.Error -> {
                        DataResult.Error(
                            data.extractException()
                        )
                    }

                    is Data.Loading -> {
                        DataResult.Loading(
                            data.getOrNull()?.map { it.toDomain() } ?: emptyList(),
                            data.extractTimestampOrNull() ?: getCurrentTimestamp()
                        )
                    }

                    Data.NotInitialized -> {
                        DataResult.Loading(
                            emptyList(),
                            getCurrentTimestamp()
                        )
                    }

                    is Data.Success -> {
                        DataResult.Success(
                            data.getOrNull()?.map { it.toDomain() } ?: emptyList(),
                            getCurrentTimestamp()
                        )
                    }
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logError(tag, e)
                DataResult.Error(e)
            }
        }

        val intervalData = interval.convert()
        val intervalDurationMs = interval.timeMillis

        val allKlines = mutableListOf<KLine>()
        val seenBeginTimes = HashSet<Long>()
        var currentEndTime = endTime
        var iterationCount = 0
        val maxIterations = 5

        // Loop until we have all data from startTime to endTime
        while (true) {
            iterationCount++
            if (iterationCount > maxIterations) {
                return DataResult.Error(
                    Exception("Data range too long: exceeded maximum iterations ($maxIterations)")
                )
            }

            val result = getKline(currentEndTime, intervalData)

            when {
                result.isException -> {
                    // Return error immediately on first error
                    return DataResult.Error(result.extractException())
                }

                result.isSuccess || result.isLoading -> {
                    val klines = result.getOrNull() ?: emptyList()

                    if (klines.isEmpty()) {
                        // No more data available
                        break
                    }

                    // Filter out duplicates and add new klines
                    val newKlines = klines.filter { kline ->
                        kline.beginTime >= startTime &&
                                kline.beginTime <= endTime &&
                                kline.beginTime !in seenBeginTimes
                    }

                    newKlines.forEach { seenBeginTimes.add(it.beginTime) }
                    allKlines.addAll(newKlines)

                    // Find the earliest time in the response
                    val earliestTime = klines.minByOrNull { it.beginTime }?.beginTime

                    if (earliestTime == null || earliestTime <= startTime - intervalDurationMs) {
                        // We've reached the start time, we have all the data
                        break
                    }

                    // Continue fetching with new end time (one interval before the earliest time)
                    currentEndTime = earliestTime - intervalDurationMs
                }
            }
        }

        // All data successfully loaded
        return DataResult.Success(allKlines.sortedBy { it.beginTime }, getCurrentTimestamp())
    }

    override suspend fun cleanOldLimitsData(allowedAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            lBankDataSource.cleanOldLimitsData(allowedAge)
        }
    }
}
