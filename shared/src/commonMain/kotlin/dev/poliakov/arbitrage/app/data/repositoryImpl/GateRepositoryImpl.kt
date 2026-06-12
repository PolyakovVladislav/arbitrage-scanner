package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.CacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.GateDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.gate.KLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convert
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges.convertGateData
import dev.poliakov.arbitrage.app.domain.GateRepository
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

class GateRepositoryImpl(
    private val gateDataSource: GateDataSource,
    private val cacheDataSource: CacheDataSource,
    scope: CoroutineScope
) : GateRepository {

    private val tag = "GateRepositoryImpl"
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
                        .filter { it.exchangeName == ExchangeName.Gate }
                }

            combine(
                gateDataSource.futuresState,
                fundingHistoryFlow
            ) { futuresState, fundingHistory ->
                convertGateData(futuresState, fundingHistory)
            }.collect {
                _exchangeFlow.emit(it)
            }
        }
    }

    override suspend fun fetchExchange(): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            gateDataSource.fetchExchangeRates()
        }
    }

    override suspend fun fetchFundingHistory(token: String, historyAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {

            val tokenData = gateDataSource.futuresState.value.getOrNull()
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
                .find {
                    it.token == token && it.exchangeName == ExchangeName.Gate
                }

            val latestFundingItem = if (fundingHistoryData?.list.isNullOrEmpty().not()) {
                fundingHistoryData?.list?.maxBy { it.settleTime }
            } else {
                null
            }

            val historyItemsList = fundingHistoryData?.list?.sortedBy { it.settleTime }
            var isSomeFundingHistoryItemsMissing = historyItemsList.isNullOrEmpty()
            historyItemsList
                ?.forEachIndexed { index, fundingItem ->
                    if (historyItemsList.size > index + 1) {
                        if (fundingItem.settleTime != historyItemsList[index + 1].settleTime - historyItemsList[index + 1].cycle * 3600000) {
                            isSomeFundingHistoryItemsMissing = true
                        }
                    } else {
                        return@forEachIndexed
                    }
                }

            val currentTimestamp = getCurrentTimestamp()
            val startTime = (currentTimestamp - historyAge - EIGHT_HOURS) / 1000
            val endTime = currentTimestamp / 1000
            val historyAgeHours = historyAge / 3600000
            val limit: Int = if (latestFundingItem == null) {
                historyAgeHours.toInt() + 8 //Gate api doesn't have collect cycle. To calculate it manually need to get one more history item
            } else if (isSomeFundingHistoryItemsMissing) {
                historyAgeHours.toInt() + 8
            } else if (getCurrentTimestamp() - latestFundingItem.settleTime >= 259200000L
            ) {
                historyAgeHours.toInt() + 8
            } else if (latestFundingItem.settleTime + updateRate > getCurrentTimestamp()
            ) {
                20
            } else {
                historyAgeHours.toInt() + 8
            }

            val fundingHistoryApiData = gateDataSource.fetchAndStoreFundingHistoryData(
                token = token,
                limit = limit,
                startTime = startTime,
                endTime = endTime,
            )
            if (fundingHistoryApiData.isSuccess.not()) {
                logError(tag, fundingHistoryApiData.extractException())
            }
        }
    }

    override suspend fun cleanOldFundingHistory(allowedAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            gateDataSource.cleanOldFundingsHistoryData(allowedAge)
        }
    }

    override suspend fun getOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot> {
        return gateDataSource.getFuturesOrderBookFlow(
            token = token,
            limit = limit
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
                val data = gateDataSource.getKlineData(
                    token = token,
                    interval = interval,
                    startTime = startTimeForApi,
                    endTime = endTimeForApi
                )

                fun KLineData.toDomain(): KLine {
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
}
