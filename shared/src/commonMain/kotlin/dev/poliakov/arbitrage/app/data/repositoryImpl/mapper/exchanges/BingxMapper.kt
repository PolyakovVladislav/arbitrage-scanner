package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFutureLimitData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convertToFundingPeriodHistoryBatch
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orMinValue
import dev.poliakov.arbitrage.app.domain.models.exchange.orNaN
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CancellationException
import kotlin.math.min

private val tag = "BingxMapper"

fun convertBingxDataList(
    fundingDataList: Data<List<BingxFundingData>>,
    askBidTickers: Data<List<BingxFutureAskBidTicker>>,
    futuresLimits: Data<List<Data<BingxFutureLimitData>>>,
    fundingHistoryList: List<FundingHistory>
): ExchangesSnapshot {
    if (fundingDataList.isException) {
        return ExchangesSnapshot(LoadStatus.ERROR, 0, fundingDataList.extractException())
    }
    if (askBidTickers.isException) {
        return ExchangesSnapshot(LoadStatus.ERROR, 0, askBidTickers.extractException())
    }
    if (fundingDataList.getOrNull().isNullOrEmpty() && askBidTickers.getOrNull().isNullOrEmpty()) {
        return ExchangesSnapshot(LoadStatus.LOADING, fundingDataList.extractTimestampOrNull() ?: 0)
    }

    val tokenList = if ((fundingDataList.getOrNull()?.size ?: 0) > (askBidTickers.getOrNull()?.size
            ?: 0)
    ) {
        fundingDataList.getOrNull()!!.map { it.token }
    } else {
        askBidTickers.getOrNull()!!.map { it.token }
    }
    val askBidTickerByToken = askBidTickers.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingByToken = fundingDataList.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingHistoryByToken = fundingHistoryList.firstByKeyIndex { it.token }
    val futuresLimitByToken =
        futuresLimits.getOrNull()?.firstByKeyIndex { it.getOrNull()?.token } ?: emptyMap()

    val result = tokenList.mapNotNull { token ->
        try {
            val askBidTicker = askBidTickerByToken[token]
            if (askBidTicker == null) {
                return@mapNotNull null
            }

            val fundingData = fundingByToken[token]
            if (fundingData == null) {
                return@mapNotNull null
            }

            val fundingHistory = fundingHistoryByToken[token]

            val currentTimestamp = getCurrentTimestamp()
            val amountTrade24Value = askBidTicker.amountTrade24h.orNaN()
            val amountTrade24Status: Byte =
                if (askBidTickers.isSuccess) LoadStatus.SUCCESS else LoadStatus.LOADING

            val limitStatus: Byte
            var limitError: Throwable? = null
            val limitShortVal: Double
            val limitLongVal: Double
            if (futuresLimits.isException) {
                limitStatus = LoadStatus.ERROR
                limitError = futuresLimits.extractException()
                limitShortVal = Double.NaN
                limitLongVal = Double.NaN
            } else {
                when (val futureLimits = futuresLimitByToken[token]) {
                    is Data.Loading -> {
                        limitShortVal = futureLimits.getOrNull()?.limitShort.orNaN()
                        limitLongVal = futureLimits.getOrNull()?.limitLong.orNaN()
                        limitStatus = LoadStatus.LOADING
                    }

                    Data.NotInitialized -> {
                        limitShortVal = Double.NaN
                        limitLongVal = Double.NaN
                        limitStatus = LoadStatus.LOADING
                    }

                    is Data.Success -> {
                        limitShortVal = futureLimits.getOrNull()?.limitShort.orNaN()
                        limitLongVal = futureLimits.getOrNull()?.limitLong.orNaN()
                        limitStatus = LoadStatus.SUCCESS
                    }

                    is Data.Error -> {
                        limitShortVal = Double.NaN
                        limitLongVal = Double.NaN
                        limitStatus = LoadStatus.ERROR
                        limitError = futuresLimits.extractException()
                    }

                    null -> {
                        limitShortVal = Double.NaN
                        limitLongVal = Double.NaN
                        limitStatus = LoadStatus.LOADING
                    }
                }
            }

            val fundingFeeValue: Float
            val fundingFeeStatus: Byte
            var fundingFeeError: Throwable? = null
            val fundingClockValue: Long
            val fundingClockStatus: Byte
            var fundingClockError: Throwable? = null
            when (fundingDataList) {
                is Data.Loading -> {
                    fundingFeeValue = fundingData.fundingRate.orNaN()
                    fundingFeeStatus = LoadStatus.LOADING
                    fundingClockValue = fundingData.nextFundingTime.orMinValue()
                    fundingClockStatus = LoadStatus.LOADING
                }

                is Data.Success -> {
                    fundingFeeValue = fundingData.fundingRate.orNaN()
                    fundingFeeStatus = LoadStatus.SUCCESS
                    fundingClockValue = fundingData.nextFundingTime.orMinValue()
                    fundingClockStatus = LoadStatus.SUCCESS
                }

                is Data.Error -> {
                    val ex = fundingDataList.extractException()
                    fundingFeeValue = Float.NaN
                    fundingFeeStatus = LoadStatus.ERROR
                    fundingFeeError = ex
                    fundingClockValue = Long.MIN_VALUE
                    fundingClockStatus = LoadStatus.ERROR
                    fundingClockError = ex
                }

                Data.NotInitialized -> {
                    fundingFeeValue = Float.NaN
                    fundingFeeStatus = LoadStatus.LOADING
                    fundingClockValue = Long.MIN_VALUE
                    fundingClockStatus = LoadStatus.LOADING
                }
            }

            val fundingTimeRateValue: Long
            val fundingTimeRateStatus: Byte
            val fundingTimeRateTs: Long = currentTimestamp

            if (fundingHistory == null) {
                fundingTimeRateValue = Long.MIN_VALUE
                fundingTimeRateStatus = LoadStatus.LOADING
            } else {
                val isUpdateTimestampOutdated: Boolean
                if (fundingHistory.list.isEmpty()) {
                    val hourFundingHistoryFetched =
                        fundingHistory.updateTimestamp - (fundingHistory.updateTimestamp % Period.ONE_HOUR.timeMillis)
                    isUpdateTimestampOutdated =
                        currentTimestamp - Period.ONE_HOUR.timeMillis >= hourFundingHistoryFetched
                    if (isUpdateTimestampOutdated) {
                        fundingTimeRateValue = Period.FOUR_HOURS.timeMillis
                        fundingTimeRateStatus = LoadStatus.LOADING
                    } else {
                        fundingTimeRateValue = Period.FOUR_HOURS.timeMillis
                        fundingTimeRateStatus = LoadStatus.SUCCESS
                    }
                } else {
                    val hourFundingHistoryFetched =
                        fundingHistory.updateTimestamp - (fundingHistory.updateTimestamp % Period.ONE_HOUR.timeMillis)
                    isUpdateTimestampOutdated =
                        currentTimestamp - Period.ONE_HOUR.timeMillis >= hourFundingHistoryFetched

                    val latestSettleTime = fundingHistory.list.first().settleTime

                    val fundingTimeRateBasedOnFundingHistory =
                        fundingData.nextFundingTime - latestSettleTime

                    if (isUpdateTimestampOutdated) {
                        if (fundingHistory.list.size >= 2) {
                            val preLatestSettleTime = fundingHistory.list[1].settleTime
                            val previousFundingTimeRate =
                                when (latestSettleTime - preLatestSettleTime) {
                                    in (Period.ONE_HOUR.timeMillis - 60_000)..(Period.ONE_HOUR.timeMillis + 60_000) ->
                                        Period.ONE_HOUR.timeMillis

                                    in (Period.TWO_HOURS.timeMillis - 60_000)..(Period.TWO_HOURS.timeMillis + 60_000) ->
                                        Period.TWO_HOURS.timeMillis

                                    in (Period.FOUR_HOURS.timeMillis - 60_000)..(Period.FOUR_HOURS.timeMillis + 60_000) ->
                                        Period.FOUR_HOURS.timeMillis

                                    in (Period.EIGHT_HOURS.timeMillis - 60_000)..(Period.EIGHT_HOURS.timeMillis + 60_000) ->
                                        Period.EIGHT_HOURS.timeMillis

                                    else -> null
                                }
                            fundingTimeRateValue = previousFundingTimeRate.orMinValue()
                            fundingTimeRateStatus = LoadStatus.LOADING
                        } else {
                            fundingTimeRateValue = Long.MIN_VALUE
                            fundingTimeRateStatus = LoadStatus.LOADING
                        }
                    } else {
                        val period = when (fundingTimeRateBasedOnFundingHistory) {
                            in (Period.ONE_HOUR.timeMillis - 60_000)..(Period.ONE_HOUR.timeMillis + 60_000) ->
                                Period.ONE_HOUR.timeMillis

                            in (Period.TWO_HOURS.timeMillis - 60_000)..(Period.TWO_HOURS.timeMillis + 60_000) ->
                                Period.TWO_HOURS.timeMillis

                            in (Period.FOUR_HOURS.timeMillis - 60_000)..(Period.FOUR_HOURS.timeMillis + 60_000) ->
                                Period.FOUR_HOURS.timeMillis

                            in (Period.EIGHT_HOURS.timeMillis - 60_000)..(Period.EIGHT_HOURS.timeMillis + 60_000) ->
                                Period.EIGHT_HOURS.timeMillis

                            else -> null
                        }
                        if (period != null) {
                            fundingTimeRateValue = period
                            fundingTimeRateStatus = LoadStatus.SUCCESS
                        } else {
                            fundingTimeRateValue = Long.MIN_VALUE
                            fundingTimeRateStatus = LoadStatus.LOADING
                        }
                    }
                }
            }

            val fundingPeriodHistory = convertToFundingPeriodHistoryBatch(
                data = fundingHistory,
                currentTimestamp = currentTimestamp
            )
            val exchange = Exchange(
                exchangeName = ExchangeName.Bingx,
                token = token,
                status = LoadStatus.SUCCESS,
                ask1 = askBidTicker.lowestAsk.orNaN(),
                ask1Status = LoadStatus.SUCCESS,
                bid1 = askBidTicker.highestBid.orNaN(),
                bid1Status = LoadStatus.SUCCESS,
                amountTrade24 = amountTrade24Value,
                amountTrade24Status = amountTrade24Status,
                limitShort = limitShortVal,
                limitShortStatus = limitStatus,
                limitShortError = limitError,
                limitLong = limitLongVal,
                limitLongStatus = limitStatus,
                limitLongError = limitError,
                fundingFee = fundingFeeValue,
                fundingFeeStatus = fundingFeeStatus,
                fundingFeeError = fundingFeeError,
                fundingClock = fundingClockValue,
                fundingClockStatus = fundingClockStatus,
                fundingClockError = fundingClockError,
                fundingTimeRate = fundingTimeRateValue,
                fundingTimeRateStatus = fundingTimeRateStatus,
                fundingTimeRateTs = fundingTimeRateTs,
                fundingFee12h = fundingPeriodHistory.fundingFee12h,
                fundingFee12hStatus = fundingPeriodHistory.fundingFee12hStatus,
                fundingFee24h = fundingPeriodHistory.fundingFee24h,
                fundingFee24hStatus = fundingPeriodHistory.fundingFee24hStatus,
                fundingFee2d = fundingPeriodHistory.fundingFee2d,
                fundingFee2dStatus = fundingPeriodHistory.fundingFee2dStatus,
                fundingFee3d = fundingPeriodHistory.fundingFee3d,
                fundingFee3dStatus = fundingPeriodHistory.fundingFee3dStatus,
                fundingFee7d = fundingPeriodHistory.fundingFee7d,
                fundingFee7dStatus = fundingPeriodHistory.fundingFee7dStatus,
                fundingFee14d = fundingPeriodHistory.fundingFee14d,
                fundingFee14dStatus = fundingPeriodHistory.fundingFee14dStatus
            )
            exchange
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logError(tag, e)
            null
        }
    }


    return ExchangesSnapshot(
        status = LoadStatus.SUCCESS,
        timestamp = min(
            fundingDataList.extractTimestampOrNull() ?: 0,
            askBidTickers.extractTimestampOrNull() ?: 0,
        ),
        exchanges = result
    )
}
