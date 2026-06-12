package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFundingTimeRateData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterVolumeTradeData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convertToFundingPeriodHistoryBatch
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orMinValue
import dev.poliakov.arbitrage.app.domain.models.exchange.orNaN
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CancellationException

private const val tag = "AsterMapper"

fun convertAsterDataList(
    fundingDataList: Data<List<AsterFundingData>>,
    askBidTickers: Data<List<AsterFutureAskBidTicker>>,
    volumesTradeData: Data<List<AsterVolumeTradeData>>,
    fundingTimeRateDataList: Data<List<AsterFundingTimeRateData>>,
    futuresLimits: Data<List<Data<AsterFutureLimitData>>>,
    fundingHistoryList: List<FundingHistory>
): ExchangesSnapshot {
    if (fundingDataList.isException) return ExchangesSnapshot(
        LoadStatus.ERROR,
        0,
        fundingDataList.extractException()
    )
    if (askBidTickers.isException) return ExchangesSnapshot(
        LoadStatus.ERROR,
        0,
        askBidTickers.extractException()
    )
    if (fundingDataList.getOrNull().isNullOrEmpty() && askBidTickers.getOrNull().isNullOrEmpty()) {
        return ExchangesSnapshot(LoadStatus.LOADING, fundingDataList.extractTimestampOrNull() ?: 0)
    }

    val tokenList =
        if ((fundingDataList.getOrNull()?.size ?: 0) > (askBidTickers.getOrNull()?.size ?: 0)) {
            fundingDataList.getOrNull()!!.map { it.token }
        } else {
            askBidTickers.getOrNull()!!.map { it.token }
        }
    val askBidTickerByToken = askBidTickers.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingByToken = fundingDataList.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingTimeRateByToken =
        fundingTimeRateDataList.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val volumeTradeByToken = volumesTradeData.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingHistoryByToken = fundingHistoryList.firstByKeyIndex { it.token }
    val futuresLimitByToken =
        futuresLimits.getOrNull()?.firstByKeyIndex { it.getOrNull()?.token } ?: emptyMap()

    val result = tokenList.mapNotNull { token ->
        try {
            val askBidTicker = askBidTickerByToken[token]
                ?: return@mapNotNull null
            val fundingData = fundingByToken[token]
            val fundingTimeRateData = fundingTimeRateByToken[token]
            val volumeTradeData = volumeTradeByToken[token]
            val fundingHistory = fundingHistoryByToken[token]

            val currentTimestamp = getCurrentTimestamp()

            val amountTrade24Value: Double
            val amountTrade24Status: Byte
            var amountTrade24Error: Throwable? = null
            when (volumesTradeData) {
                is Data.Error -> {
                    amountTrade24Value = Double.NaN
                    amountTrade24Status = LoadStatus.ERROR
                    amountTrade24Error = volumesTradeData.extractException()
                }

                is Data.Loading -> {
                    amountTrade24Value = volumeTradeData?.amount24h.orNaN()
                    amountTrade24Status = LoadStatus.LOADING
                }

                is Data.Success -> {
                    if (volumeTradeData == null) {
                        amountTrade24Value = Double.NaN
                        amountTrade24Status = LoadStatus.LOADING
                    } else {
                        amountTrade24Value = volumeTradeData.amount24h
                        amountTrade24Status = LoadStatus.SUCCESS
                    }
                }

                Data.NotInitialized -> {
                    amountTrade24Value = Double.NaN
                    amountTrade24Status = LoadStatus.LOADING
                }
            }

            val fundingFeeValue: Float
            val fundingFeeStatus: Byte
            var fundingFeeError: Throwable? = null
            val fundingClockValue: Long
            val fundingClockStatus: Byte
            var fundingClockError: Throwable? = null
            when (fundingDataList) {
                is Data.Error -> {
                    val ex = fundingDataList.extractException()
                    fundingFeeValue = Float.NaN
                    fundingFeeStatus = LoadStatus.ERROR
                    fundingFeeError = ex
                    fundingClockValue = Long.MIN_VALUE
                    fundingClockStatus = LoadStatus.ERROR
                    fundingClockError = ex
                }

                is Data.Loading -> {
                    fundingFeeValue = fundingData?.fundingRate.orNaN()
                    fundingFeeStatus = LoadStatus.LOADING
                    fundingClockValue = fundingData?.nextFundingTime.orMinValue()
                    fundingClockStatus = LoadStatus.LOADING
                }

                is Data.Success -> {
                    fundingFeeValue = fundingData?.fundingRate.orNaN()
                    fundingFeeStatus = LoadStatus.SUCCESS
                    fundingClockValue = fundingData?.nextFundingTime.orMinValue()
                    fundingClockStatus = LoadStatus.SUCCESS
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
            val fundingTimeRateTs: Long
            var fundingTimeRateError: Throwable? = null
            when (fundingTimeRateDataList) {
                is Data.Error -> {
                    fundingTimeRateValue = Long.MIN_VALUE
                    fundingTimeRateStatus = LoadStatus.ERROR
                    fundingTimeRateTs = 0L
                    fundingTimeRateError = fundingTimeRateDataList.extractException()
                }

                is Data.Loading -> {
                    fundingTimeRateValue = fundingTimeRateData?.fundingTimeRate.orMinValue()
                    fundingTimeRateStatus = LoadStatus.LOADING
                    fundingTimeRateTs = fundingTimeRateDataList.extractTimestamp()
                }

                is Data.Success -> {
                    fundingTimeRateValue = fundingTimeRateData?.fundingTimeRate.orMinValue()
                    fundingTimeRateStatus = LoadStatus.SUCCESS
                    fundingTimeRateTs = fundingTimeRateDataList.extractTimestamp()
                }

                Data.NotInitialized -> {
                    fundingTimeRateValue = Long.MIN_VALUE
                    fundingTimeRateStatus = LoadStatus.LOADING
                    fundingTimeRateTs = currentTimestamp
                }
            }

            val limitEntry = futuresLimitByToken[token]?.getOrNull()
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
                limitStatus = LoadStatus.SUCCESS
                limitShortVal = limitEntry?.limitShort.orNaN()
                limitLongVal = limitEntry?.limitLong.orNaN()
            }

            if (amountTrade24Status == LoadStatus.ERROR) throw IllegalStateException("Data is Error object")

            val isLoading =
                amountTrade24Status == LoadStatus.LOADING ||
                        fundingFeeStatus == LoadStatus.LOADING || fundingClockStatus == LoadStatus.LOADING || fundingTimeRateStatus == LoadStatus.LOADING

            val fundingPeriodHistory = convertToFundingPeriodHistoryBatch(
                data = fundingHistory,
                currentTimestamp = currentTimestamp
            )
            val exchange = Exchange(
                exchangeName = ExchangeName.Aster,
                token = token,
                status = if (isLoading) LoadStatus.LOADING else LoadStatus.SUCCESS,
                ask1 = askBidTicker.lowestAsk.orNaN(),
                ask1Status = LoadStatus.SUCCESS,
                bid1 = askBidTicker.highestBid.orNaN(),
                bid1Status = LoadStatus.SUCCESS,
                amountTrade24 = amountTrade24Value,
                amountTrade24Status = amountTrade24Status,
                amountTrade24Error = amountTrade24Error,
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

            exchange
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logError(tag, e)
            null
        }
    }

    val maxTimestamp = listOfNotNull(
        fundingDataList.extractTimestampOrNull(),
        askBidTickers.extractTimestampOrNull(),
        volumesTradeData.extractTimestampOrNull(),
        fundingTimeRateDataList.extractTimestampOrNull(),
        futuresLimits.extractTimestampOrNull()
    ).maxOrNull() ?: 0

    return ExchangesSnapshot(
        status = if (result.any { it.status == LoadStatus.SUCCESS }) LoadStatus.SUCCESS else LoadStatus.LOADING,
        timestamp = maxTimestamp,
        exchanges = result
    )
}
