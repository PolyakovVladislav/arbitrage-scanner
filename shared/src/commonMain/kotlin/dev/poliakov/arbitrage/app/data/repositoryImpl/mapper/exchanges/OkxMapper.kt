package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.OkxFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.OkxFutureAskBidTicker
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

private const val tag = "OkxMapper"

fun convertOkxDataList(
    fundingDataList: Data<List<Data<OkxFundingData>>>,
    askBidTickers: Data<List<OkxFutureAskBidTicker>>,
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

    val fundingTokens =
        fundingDataList.getOrNull()?.mapNotNull { it.getOrNull()?.token } ?: emptyList()
    val tickerTokens = askBidTickers.getOrNull()?.map { it.token } ?: emptyList()

    if (fundingTokens.isEmpty() && tickerTokens.isEmpty()) {
        return ExchangesSnapshot(LoadStatus.LOADING, fundingDataList.extractTimestampOrNull() ?: 0)
    }

    val tokenList = if (fundingTokens.size > tickerTokens.size) fundingTokens else tickerTokens
    val askBidTickerByToken = askBidTickers.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingDataByToken =
        fundingDataList.getOrNull()?.firstByKeyIndex { it.getOrNull()?.token } ?: emptyMap()
    val fundingHistoryByToken = fundingHistoryList.firstByKeyIndex { it.token }

    val result = tokenList.mapNotNull { token ->
        try {
            val askBidTicker = askBidTickerByToken[token]
                ?: return@mapNotNull null
            val fundingDataItem = fundingDataByToken[token]
            val fundingHistory = fundingHistoryByToken[token]

            val currentTimestamp = getCurrentTimestamp()

            val fundingFeeValue: Float
            val fundingFeeStatus: Byte
            var fundingFeeError: Throwable? = null
            val fundingClockValue: Long
            val fundingClockStatus: Byte
            var fundingClockError: Throwable? = null
            val fundingTimeRateValue: Long
            val fundingTimeRateStatus: Byte
            val fundingTimeRateTs: Long
            var fundingTimeRateError: Throwable? = null

            if (fundingDataItem?.getOrNull() == null) {
                val ts = if (fundingDataList.isLoading) 0L else currentTimestamp
                fundingFeeValue = Float.NaN
                fundingFeeStatus = LoadStatus.LOADING
                fundingClockValue = Long.MIN_VALUE
                fundingClockStatus = LoadStatus.LOADING
                fundingTimeRateValue = Long.MIN_VALUE
                fundingTimeRateStatus = LoadStatus.LOADING
                fundingTimeRateTs = ts
            } else {
                when (fundingDataItem) {
                    is Data.Error -> {
                        val ex = fundingDataItem.exception
                        fundingFeeValue = Float.NaN
                        fundingFeeStatus = LoadStatus.ERROR
                        fundingFeeError = ex
                        fundingClockValue = Long.MIN_VALUE
                        fundingClockStatus = LoadStatus.ERROR
                        fundingClockError = ex
                        fundingTimeRateValue = Long.MIN_VALUE
                        fundingTimeRateStatus = LoadStatus.ERROR
                        fundingTimeRateTs = 0L
                        fundingTimeRateError = ex
                    }

                    is Data.Loading -> {
                        val ts = fundingDataItem.extractTimestamp()
                        fundingFeeValue = fundingDataItem.data.fundingRate.orNaN()
                        fundingFeeStatus = LoadStatus.LOADING
                        fundingClockValue = fundingDataItem.data.fundingTime.orMinValue()
                        fundingClockStatus = LoadStatus.LOADING
                        fundingTimeRateValue = fundingDataItem.data.fundingTimeRate.orMinValue()
                        fundingTimeRateStatus = LoadStatus.LOADING
                        fundingTimeRateTs = ts
                    }

                    is Data.Success -> {
                        val ts = fundingDataItem.extractTimestamp()
                        fundingFeeValue = fundingDataItem.data.fundingRate.orNaN()
                        fundingFeeStatus = LoadStatus.SUCCESS
                        fundingClockValue = fundingDataItem.data.fundingTime.orMinValue()
                        fundingClockStatus = LoadStatus.SUCCESS
                        fundingTimeRateValue = fundingDataItem.data.fundingTimeRate.orMinValue()
                        fundingTimeRateStatus = LoadStatus.SUCCESS
                        fundingTimeRateTs = ts
                    }

                    is Data.NotInitialized -> {
                        if (fundingDataList.isLoading) {
                            fundingFeeValue = Float.NaN
                            fundingFeeStatus = LoadStatus.LOADING
                            fundingClockValue = Long.MIN_VALUE
                            fundingClockStatus = LoadStatus.LOADING
                            fundingTimeRateValue = Long.MIN_VALUE
                            fundingTimeRateStatus = LoadStatus.LOADING
                            fundingTimeRateTs = 0L
                        } else {
                            val ex = IllegalStateException("Unknown error")
                            fundingFeeValue = Float.NaN
                            fundingFeeStatus = LoadStatus.ERROR
                            fundingFeeError = ex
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

            val isLoading =
                fundingFeeStatus == LoadStatus.LOADING || fundingClockStatus == LoadStatus.LOADING ||
                        fundingTimeRateStatus == LoadStatus.LOADING ||
                        fundingDataItem?.isLoading == true

            val fundingPeriodHistory = convertToFundingPeriodHistoryBatch(
                data = fundingHistory,
                currentTimestamp = currentTimestamp
            )
            val exchange = Exchange(
                exchangeName = ExchangeName.Okx,
                token = token,
                status = if (isLoading) LoadStatus.LOADING else LoadStatus.SUCCESS,
                ask1 = askBidTicker.lowestAsk.orNaN(),
                ask1Status = LoadStatus.SUCCESS,
                bid1 = askBidTicker.highestBid.orNaN(),
                bid1Status = LoadStatus.SUCCESS,
                amountTrade24 = askBidTicker.amount24h.orNaN(),
                amountTrade24Status = LoadStatus.SUCCESS,
                limitShort = Double.NaN,
                limitShortStatus = LoadStatus.SUCCESS,
                limitLong = Double.NaN,
                limitLongStatus = LoadStatus.SUCCESS,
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
        askBidTickers.extractTimestampOrNull()
    ).maxOrNull() ?: 0

    return when {
        fundingDataList.isException -> {
            ExchangesSnapshot(LoadStatus.ERROR, 0, fundingDataList.extractException())
        }

        fundingDataList.isLoading -> {
            ExchangesSnapshot(LoadStatus.LOADING, maxTimestamp, exchanges = result)
        }

        fundingDataList.isSuccess && result.any { it.status == LoadStatus.SUCCESS } -> {
            ExchangesSnapshot(LoadStatus.SUCCESS, maxTimestamp, exchanges = result)
        }

        result.any { it.status == LoadStatus.SUCCESS } -> {
            ExchangesSnapshot(LoadStatus.SUCCESS, maxTimestamp, exchanges = result)
        }

        else -> {
            ExchangesSnapshot(LoadStatus.LOADING, maxTimestamp, exchanges = result)
        }
    }
}
