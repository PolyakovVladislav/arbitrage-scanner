package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.CacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.MexcDataSource
import dev.poliakov.arbitrage.app.data.dataSource.RemoteConfigDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcKLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convert
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges.convertMexcData
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.KLine
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.executeSafeWithLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class MexcRepositoryImpl(
    private val mexcDataSource: MexcDataSource,
    private val cacheDataSource: CacheDataSource,
    remoteConfigDataSource: RemoteConfigDataSource,
    scope: CoroutineScope
) : MexcRepository {

    private val tag = "MexcRepositoryImpl"
    private val ONE_HOUR = 60 * 60 * 1000L
    private val EIGHT_HOURS = 8 * 60 * 60 * 1000L

    private val _exchangeFlow = MutableStateFlow(
        ExchangesSnapshot(
            LoadStatus.LOADING,
            0//TODO Why do we need 0 timestamp? Remove this field at all
        )
    )
    override val exchangeFlow: StateFlow<ExchangesSnapshot> = _exchangeFlow

    init {
        scope.launch {
            val fundingHistoryFlow = cacheDataSource
                .fundingHistoryFlow
                .map { list ->
                    list
                        .filter { it.exchangeName == ExchangeName.Mexc }
                }

            combine(
                mexcDataSource.futurePriceState,
                mexcDataSource.futureFundingState,
                fundingHistoryFlow,
                mexcDataSource.futuresLimitDataState
            ) { futurePriceState, fundingState, fundingHistory, futureLimit ->
                convertMexcData(
                    futurePriceState,
                    fundingState,
                    fundingHistory,
                    futureLimit
                )
            }.collect {
                _exchangeFlow.emit(it)
            }
        }

        scope.launch {
            mexcDataSource.apiMistakes = remoteConfigDataSource.getMexcApiMistakes().map {
                it.key to it.value
            }
        }
    }

    override suspend fun fetchPricesAndFundings(): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            mexcDataSource.fetchPricesAndFundings()
        }
    }

    override suspend fun fetchLimits(): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            mexcDataSource.fetchContractDetails()
        }
    }

    override suspend fun fetchFundingsTimeRate(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>
    ): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            mexcDataSource.fetchFundings(
                useCacheAllowedAge,
                useCacheAllowedAndUpdateAge,
                priorityTokens
            )
        }
    }

    override suspend fun fetchFundingTimeRate(
        token: String,
        useCacheAllowedAge: Long
    ): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            mexcDataSource.fetchFunding(
                token,
                useCacheAllowedAge
            )
        }
    }

    override suspend fun fetchFundingHistory(token: String, historyAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            var isFetchRequired = true
            var fetchesCounter = 0

            val tokenData = mexcDataSource.futureFundingState.value.getOrNull()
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
                .find { it.token == token && it.exchangeName == ExchangeName.Mexc }

            val latestFundingItem = if (fundingHistoryData?.list.isNullOrEmpty().not()) {
                fundingHistoryData?.list?.maxBy { it.settleTime }
            } else {
                null
            }

            var isDataInMiddleMissing = false
            var isEarliestFundingMissing = false

            val list = fundingHistoryData?.list

            if (list.isNullOrEmpty().not()) {
                list!!.forEachIndexed { index, fundingItem ->
                    if (fundingHistoryData.list.size > index + 1) {
                        if (fundingItem.settleTime != list[index + 1].settleTime + list[index + 1].cycle) {
                            isDataInMiddleMissing = true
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

            var pageNo = 1
            val historyAgeHours = (historyAge + EIGHT_HOURS) / 3600000f
            val pageSize: Int = if (latestFundingItem == null) {
                historyAgeHours.toInt()
            } else if (isDataInMiddleMissing || isEarliestFundingMissing) {
                historyAgeHours.toInt()
            } else if (getCurrentTimestamp() - latestFundingItem.settleTime >= 259200000L
            ) {
                historyAgeHours.toInt()
            } else if (latestFundingItem.settleTime + updateRate > getCurrentTimestamp()
            ) {
                20
            } else {
                historyAgeHours.toInt()
            }

            while (isFetchRequired) {
                if (fetchesCounter > (historyAgeHours / pageSize) + 1) {
                    throw Exception("Too many fetches of Mexc")
                }
                val mexcPageDataResult = mexcDataSource.fetchAndStoreFundingHistoryData(
                    token = token,
                    pageSize = pageSize,
                    pageNum = pageNo
                )
                if (mexcPageDataResult.isSuccess) {
                    val mexcPageData = mexcPageDataResult.getOrNull()!!
                    if (mexcPageData.totalPage <= pageNo) {
                        isFetchRequired = false
                    } else {
                        if (mexcPageData.list.minBy { it.settleTime }.settleTime >= getCurrentTimestamp() - historyAge
                        ) {
                            pageNo += 1
                        } else {
                            isFetchRequired = false
                        }
                    }
                } else {
                    logError(tag, mexcPageDataResult.extractException())
                    isFetchRequired = false
                }
                fetchesCounter += 1
            }
        }
    }

    override suspend fun cleanOldFundingHistory(allowedAge: Long) {
        mexcDataSource.cleanOldFundingsHistoryData(allowedAge)
    }

    override suspend fun getOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        return mexcDataSource.getFuturesOrderBookFlow(
            token = token
        )
    }

    override suspend fun getKlineData(
        token: String,
        startTime: Long,
        endTime: Long,
        interval: Interval
    ): DataResult<List<KLine>> {

        suspend fun getKline(
            startTimeForApi: Long,
            endTimeForApi: Long,
            interval: IntervalData
        ): DataResult<List<KLine>> {
            return try {
                val data = mexcDataSource.getKlineData(
                    token = token,
                    interval = interval,
                    startTime = startTimeForApi,
                    endTime = endTimeForApi
                )

                fun MexcKLineData.toDomain(): KLine {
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
        var currentStartTime = startTime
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

            // Calculate end time for this request (max 1000 candles per request)
            val maxCandlesPerRequest = 1000
            val requestEndTime = minOf(
                currentStartTime + (maxCandlesPerRequest * intervalDurationMs),
                endTime
            )

            val result = getKline(currentStartTime, requestEndTime, intervalData)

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

                    // Find the latest time in the response
                    val latestTime = klines.maxByOrNull { it.beginTime }?.beginTime

                    if (latestTime == null || latestTime >= endTime - intervalDurationMs) {
                        // We've reached the end time, we have all the data
                        break
                    }

                    // Continue fetching with new start time (one interval after the latest time)
                    currentStartTime = latestTime + intervalDurationMs
                }
            }
        }

        // All data successfully loaded
        return DataResult.Success(allKlines.sortedBy { it.beginTime }, getCurrentTimestamp())
    }

    override suspend fun cleanOldFundingData(allowedAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            mexcDataSource.cleanOldFundingsHistoryData(allowedAge)
        }
    }
}
