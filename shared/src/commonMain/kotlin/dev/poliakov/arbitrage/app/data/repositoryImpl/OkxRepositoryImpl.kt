package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.CacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.OkxDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.KLineData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convert
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges.convertOkxDataList
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.KLine
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.combineLatestAny
import dev.poliakov.arbitrage.utils.executeSafeWithLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class OkxRepositoryImpl(
    private val okxDataSource: OkxDataSource,
    private val cacheDataSource: CacheDataSource,
    scope: CoroutineScope
) : OkxRepository {

    private val tag = "OkxRepositoryImpl"

    override val exchangeFlow: MutableStateFlow<ExchangesSnapshot> =
        MutableStateFlow(ExchangesSnapshot(LoadStatus.LOADING, getCurrentTimestamp()))

    init {
        scope.launch {
            val fundingHistoryFlow = cacheDataSource
                .fundingHistoryFlow
                .map { list -> list.filter { it.exchangeName == ExchangeName.Okx } }

            combineLatestAny(
                okxDataSource.fundingDataState,
                okxDataSource.askBidTickerDataState,
                fundingHistoryFlow
            ) { fundingData, askBidTickers, futureHistory ->
                convertOkxDataList(
                    fundingData,
                    askBidTickers,
                    futureHistory
                )
            }.collect { exchangeFlow.emit(it) }
        }
    }

    override suspend fun fetchFutures(): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            okxDataSource.fetchAskBidTickers()
        }
    }

    override suspend fun fetchFundingsTimeRate(): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            okxDataSource.fetchFundings()
        }
    }

    override suspend fun fetchFundingTimeRate(
        token: String
    ): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            okxDataSource.fetchFunding(token, useCacheAllowedAge = 0L)
        }
    }

    override suspend fun fetchFundingHistory(token: String, historyAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            val fundingHistoryData = cacheDataSource
                .fundingHistoryFlow
                .first()
                .find { it.token == token && it.exchangeName == ExchangeName.Okx }

            val latestFundingItem = if (fundingHistoryData?.list.isNullOrEmpty().not()) {
                fundingHistoryData.list.maxBy { it.settleTime }
            } else null

            val historyItemsList = fundingHistoryData?.list?.sortedBy { it.settleTime }
            var isSomeFundingHistoryItemsMissing = historyItemsList.isNullOrEmpty()
            historyItemsList?.forEachIndexed { index, fundingItem ->
                if (historyItemsList.size > index + 1) {
                    if (fundingItem.settleTime != historyItemsList[index + 1].settleTime - historyItemsList[index + 1].cycle * 3600000) {
                        isSomeFundingHistoryItemsMissing = true
                    }
                }
            }

            val currentTimestamp = getCurrentTimestamp()
            val startTime = currentTimestamp - historyAge - Period.EIGHT_HOURS.timeMillis
            val endTime = currentTimestamp
            val historyAgeHours = historyAge / 3600000
            val calculatedLimit: Int = if (latestFundingItem == null) {
                historyAgeHours.toInt()
            } else if (isSomeFundingHistoryItemsMissing) {
                historyAgeHours.toInt()
            } else if (currentTimestamp - latestFundingItem.settleTime >= 259200000L) {
                historyAgeHours.toInt()
            } else if (latestFundingItem.settleTime + Period.EIGHT_HOURS.timeMillis > getCurrentTimestamp()) {
                20
            } else {
                historyAgeHours.toInt()
            }
            val limit = if (calculatedLimit > 100) 100 else calculatedLimit

            val hasRecordOlderThanStartTime =
                fundingHistoryData?.list?.any { it.settleTime < startTime } ?: false
            val (requestStartTime, requestEndTime, requestLimit) = if (hasRecordOlderThanStartTime) {
                Triple(startTime, endTime, limit)
            } else {
                Triple(null, null, null)
            }

            val fundingHistoryResponseData = okxDataSource.fetchAndStoreFundingHistoryData(
                token = token,
                startTime = requestStartTime,
                endTime = requestEndTime,
                limit = requestLimit
            )
            if (fundingHistoryResponseData.isSuccess.not()) {
                logError(tag, fundingHistoryResponseData.extractException())
                throw fundingHistoryResponseData.extractException()
            }
        }
    }

    override suspend fun getOrderBookFlow(token: String, limit: Int): Flow<OrderBookSnapshot> {
        return okxDataSource.getFuturesOrderBookFlow(token = token, limit = limit)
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
                val data = okxDataSource.getKlineData(
                    token = token,
                    interval = interval,
                    limit = 300,
                    startTime = startTimeForApi,
                    endTime = endTimeForApi
                )

                fun KLineData.toDomain(): KLine =
                    KLine(openPrice = openPrice, beginTime = beginTime)
                when (data) {
                    is Data.Error -> DataResult.Error(data.extractException())
                    is Data.Loading -> DataResult.Loading(data.getOrNull()?.map { it.toDomain() }
                        ?: emptyList(), data.extractTimestampOrNull() ?: getCurrentTimestamp())

                    Data.NotInitialized -> DataResult.Loading(emptyList(), getCurrentTimestamp())
                    is Data.Success -> DataResult.Success(data.getOrNull()?.map { it.toDomain() }
                        ?: emptyList(), getCurrentTimestamp())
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
        val maxIterations = 10

        while (true) {
            iterationCount++
            if (iterationCount > maxIterations) {
                return DataResult.Error(Exception("Data range too long: exceeded maximum iterations ($maxIterations)"))
            }
            val maxCandlesPerRequest = 300
            val requestEndTime =
                minOf(currentStartTime + (maxCandlesPerRequest * intervalDurationMs), endTime)
            val result = getKline(currentStartTime, requestEndTime, intervalData)

            when {
                result.isException -> return DataResult.Error(result.extractException())
                result.isSuccess || result.isLoading -> {
                    val klines = result.getOrNull() ?: emptyList()
                    if (klines.isEmpty()) break
                    val newKlines = klines.filter { kline ->
                        kline.beginTime >= startTime &&
                                kline.beginTime <= endTime &&
                                kline.beginTime !in seenBeginTimes
                    }
                    newKlines.forEach { seenBeginTimes.add(it.beginTime) }
                    allKlines.addAll(newKlines)
                    val latestTime = klines.maxByOrNull { it.beginTime }?.beginTime
                    if (latestTime == null || latestTime >= endTime - intervalDurationMs) break
                    currentStartTime = latestTime + intervalDurationMs
                }
            }
        }

        return DataResult.Success(allKlines.sortedBy { it.beginTime }, getCurrentTimestamp())
    }

    override suspend fun cleanOldFundingData(allowedAge: Long): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            okxDataSource.cleanOldFundingsData(allowedAge)
        }
    }
}
