package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFutureFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFuturePriceData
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
import kotlin.math.min

private const val tag = "convertMexcData"

fun convertMexcData(
    futurePriceDataList: Data<List<Data<MexcFuturePriceData>>>,
    futureFundingDataList: Data<List<Data<MexcFutureFundingData>>>,
    futureFundingHistoryDataList: List<FundingHistory>,
    futureLimitsData: Data<List<Data<MexcFutureLimitData>>>
): ExchangesSnapshot {
    val currentTimestamp = System.currentTimeMillis()
    val resultList = mutableListOf<Exchange>()
    val futureFundingByToken =
        futureFundingDataList.getOrNull()?.firstByKeyIndex { it.getOrNull()?.token } ?: emptyMap()
    val fundingHistoryByToken = futureFundingHistoryDataList.firstByKeyIndex { it.token }
    val futureLimitsByToken =
        futureLimitsData.getOrNull()?.firstByKeyIndex { it.getOrNull()?.token } ?: emptyMap()

    futurePriceDataList.getOrNull()?.forEach { mexcFuturePriceData ->
        val token = mexcFuturePriceData.getOrNull()?.token ?: return@forEach
        val mexcFutureFundingData = futureFundingByToken[token]
        val mexcFutureFundingHistoryData = fundingHistoryByToken[token]

        val ask1Raw: Double?
        val bid1Raw: Double?
        val amountTrade24Raw: Double?
        val fundingFeeRaw: Float?
        val fundingClockValue: Long
        val fundingClockStatus: Byte
        var fundingClockError: Throwable? = null
        val fundingTimeRateValue: Long
        val fundingTimeRateStatus: Byte
        val fundingTimeRateTs: Long
        var fundingTimeRateError: Throwable? = null

        val fundingPeriodHistory = convertToFundingPeriodHistoryBatch(
            data = mexcFutureFundingHistoryData,
            currentTimestamp = currentTimestamp
        )

        when (mexcFuturePriceData) {
            is Data.Error -> {
                fundingFeeRaw = null
                ask1Raw = null
                bid1Raw = null
                amountTrade24Raw = null
            }

            is Data.Loading -> {
                fundingFeeRaw = mexcFuturePriceData.data.fundingFee
                ask1Raw = mexcFuturePriceData.data.lowestAsk
                bid1Raw = mexcFuturePriceData.data.highestBid
                amountTrade24Raw = mexcFuturePriceData.data.amountTrade24
            }

            is Data.Success -> {
                fundingFeeRaw = mexcFuturePriceData.data.fundingFee
                ask1Raw = mexcFuturePriceData.data.lowestAsk
                bid1Raw = mexcFuturePriceData.data.highestBid
                amountTrade24Raw = mexcFuturePriceData.data.amountTrade24
            }

            else -> return@forEach
        }

        if (mexcFutureFundingData?.getOrNull() == null) {
            if (mexcFutureFundingHistoryData == null) {
                fundingClockValue = Long.MIN_VALUE
                fundingClockStatus = LoadStatus.LOADING
                fundingTimeRateValue = Long.MIN_VALUE
                fundingTimeRateStatus = LoadStatus.LOADING
                fundingTimeRateTs = currentTimestamp
            } else {
                val hourFundingHistoryFetched =
                    mexcFutureFundingHistoryData.updateTimestamp - (mexcFutureFundingHistoryData.updateTimestamp % Period.ONE_HOUR.timeMillis)
                val isUpdateTimestampOutdated =
                    currentTimestamp - Period.ONE_HOUR.timeMillis >= hourFundingHistoryFetched

                val list = mexcFutureFundingHistoryData.list

                if (list.size < 2) {
                    fundingClockValue = Long.MIN_VALUE
                    fundingClockStatus = LoadStatus.LOADING
                    fundingTimeRateValue = Long.MIN_VALUE
                    fundingTimeRateStatus = LoadStatus.LOADING
                    fundingTimeRateTs = currentTimestamp
                } else {
                    val latestSettleTime = list[0].settleTime
                    val preLatestSettleTime = list[1].settleTime
                    val diff = latestSettleTime - preLatestSettleTime

                    val period: Long? = when (diff) {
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

                    if (period == null) {
                        fundingClockValue = Long.MIN_VALUE
                        fundingClockStatus = LoadStatus.LOADING
                        fundingTimeRateValue = Long.MIN_VALUE
                        fundingTimeRateStatus = LoadStatus.LOADING
                        fundingTimeRateTs = currentTimestamp
                    } else {
                        val nextFundingTime = latestSettleTime + period

                        if (isUpdateTimestampOutdated) {
                            fundingClockValue = nextFundingTime
                            fundingClockStatus = LoadStatus.LOADING
                            fundingTimeRateValue = period
                            fundingTimeRateStatus = LoadStatus.LOADING
                            fundingTimeRateTs = currentTimestamp
                        } else {
                            fundingClockValue = nextFundingTime
                            fundingClockStatus = LoadStatus.SUCCESS
                            fundingTimeRateValue = period
                            fundingTimeRateStatus = LoadStatus.SUCCESS
                            fundingTimeRateTs = currentTimestamp
                        }
                    }
                }
            }
        } else {
            when (mexcFutureFundingData) {
                is Data.Error -> {
                    val ex = mexcFutureFundingData.exception
                    fundingClockValue = Long.MIN_VALUE
                    fundingClockStatus = LoadStatus.ERROR
                    fundingClockError = ex
                    fundingTimeRateValue = Long.MIN_VALUE
                    fundingTimeRateStatus = LoadStatus.ERROR
                    fundingTimeRateTs = 0L
                    fundingTimeRateError = ex
                }

                is Data.Loading -> {
                    val ts = mexcFutureFundingData.extractTimestamp()
                    fundingClockValue = mexcFutureFundingData.data.fundingClock.orMinValue()
                    fundingClockStatus = LoadStatus.LOADING
                    fundingTimeRateValue = mexcFutureFundingData.data.fundingTimeRate.orMinValue()
                    fundingTimeRateStatus = LoadStatus.LOADING
                    fundingTimeRateTs = ts
                }

                is Data.Success -> {
                    val ts = mexcFutureFundingData.extractTimestamp()
                    fundingClockValue = mexcFutureFundingData.data.fundingClock.orMinValue()
                    fundingClockStatus = LoadStatus.SUCCESS
                    fundingTimeRateValue = mexcFutureFundingData.data.fundingTimeRate.orMinValue()
                    fundingTimeRateStatus = LoadStatus.SUCCESS
                    fundingTimeRateTs = ts
                }

                is Data.NotInitialized -> {
                    if (futureFundingDataList.isLoading) {
                        fundingClockValue = Long.MIN_VALUE
                        fundingClockStatus = LoadStatus.LOADING
                        fundingTimeRateValue = Long.MIN_VALUE
                        fundingTimeRateStatus = LoadStatus.LOADING
                        fundingTimeRateTs = 0L
                    } else {
                        val ex = IllegalStateException("Unknown error")
                        fundingClockValue = Long.MIN_VALUE
                        fundingClockStatus = LoadStatus.ERROR
                        fundingClockError = ex
                        fundingTimeRateValue = Long.MIN_VALUE
                        fundingTimeRateStatus = LoadStatus.ERROR
                        fundingTimeRateTs = 0L
                        fundingTimeRateError = ex
                    }
                }
            }
        }

        val limitLongVal: Double
        val limitShortVal: Double
        val limitStatus: Byte
        var limitError: Throwable? = null
        if (futureLimitsData.isException) {
            limitLongVal = Double.NaN
            limitShortVal = Double.NaN
            limitStatus = LoadStatus.ERROR
            limitError = futureLimitsData.extractException()
        } else {
            when (val limitData = futureLimitsByToken[token]) {
                is Data.Error -> {
                    limitLongVal = Double.NaN
                    limitShortVal = Double.NaN
                    limitStatus = LoadStatus.ERROR
                    limitError = limitData.exception
                }

                is Data.Loading -> {
                    limitLongVal = limitData.getOrNull()?.limitLong.orNaN()
                    limitShortVal = limitData.getOrNull()?.limitShort.orNaN()
                    limitStatus = LoadStatus.LOADING
                }

                is Data.Success -> {
                    limitLongVal = limitData.getOrNull()?.limitLong.orNaN()
                    limitShortVal = limitData.getOrNull()?.limitShort.orNaN()
                    limitStatus = LoadStatus.SUCCESS
                }

                is Data.NotInitialized, null -> {
                    limitLongVal = Double.NaN
                    limitShortVal = Double.NaN
                    limitStatus = LoadStatus.LOADING
                }
            }
        }

        val perTokenStatus: Byte = when {
            mexcFuturePriceData.isException -> return@forEach
            mexcFuturePriceData.isLoading || mexcFutureFundingData?.isLoading == true -> LoadStatus.LOADING
            mexcFuturePriceData.isSuccess -> LoadStatus.SUCCESS
            mexcFuturePriceData.isNotInitialized && mexcFutureFundingData?.isNotInitialized == true -> return@forEach
            else -> {
                logError(tag, IllegalStateException("Else branch shouldn't be reached"))
                return@forEach
            }
        }
        val exchange = if (mexcFuturePriceData.isException) {
            null
        } else {
            Exchange(
                exchangeName = ExchangeName.Mexc,
                token = token,
                status = perTokenStatus,
                ask1 = ask1Raw.orNaN(),
                ask1Status = LoadStatus.SUCCESS,
                bid1 = bid1Raw.orNaN(),
                bid1Status = LoadStatus.SUCCESS,
                amountTrade24 = amountTrade24Raw!!,
                amountTrade24Status = LoadStatus.SUCCESS,
                limitLong = limitLongVal,
                limitLongStatus = limitStatus,
                limitLongError = limitError,
                limitShort = limitShortVal,
                limitShortStatus = limitStatus,
                limitShortError = limitError,
                fundingFee = fundingFeeRaw.orNaN(),
                fundingFeeStatus = LoadStatus.SUCCESS,
                fundingClock = fundingClockValue,
                fundingClockStatus = fundingClockStatus,
                fundingClockError = fundingClockError,
                fundingTimeRate = fundingTimeRateValue,
                fundingTimeRateStatus = fundingTimeRateStatus,
                fundingTimeRateTs = fundingTimeRateTs,
                fundingTimeRateError = fundingTimeRateError,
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
        }

        resultList.add(exchange!!)
    }

    val timestamp = min(
        futurePriceDataList.extractTimestampOrNull() ?: getCurrentTimestamp(),
        futureFundingDataList.extractTimestampOrNull() ?: getCurrentTimestamp()
    )

    return when {
        futurePriceDataList.isException -> {
            ExchangesSnapshot(LoadStatus.ERROR, 0, futurePriceDataList.extractException())
        }

        futureFundingDataList.isException -> {
            ExchangesSnapshot(LoadStatus.ERROR, 0, futureFundingDataList.extractException())
        }

        futurePriceDataList.isLoading || futureFundingDataList.isLoading -> {
            ExchangesSnapshot(LoadStatus.LOADING, timestamp, exchanges = resultList)
        }

        futurePriceDataList.isSuccess && futureFundingDataList.isSuccess -> {
            ExchangesSnapshot(LoadStatus.SUCCESS, timestamp, exchanges = resultList)
        }

        else -> {
            ExchangesSnapshot(
                LoadStatus.ERROR,
                0,
                IllegalStateException("Else branch shouldn't be reached")
            )
        }
    }
}
