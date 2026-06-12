package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFundingTimeRateData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceVolumeTradeData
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
import kotlin.math.min

private val tag = "BinanceMapper"

fun convertBinanceData(
    fundingsData: Data<List<BinanceFundingData>>,
    askBitTickersData: Data<List<BinanceFutureAskBidTicker>>,
    fundingTimeRateListData: Data<List<BinanceFundingTimeRateData>>,
    volumesTradeData: Data<List<BinanceVolumeTradeData>>,
    binanceFundingHistoryDataList: List<FundingHistory>
): ExchangesSnapshot {
    if (fundingsData.isException) {
        return ExchangesSnapshot(LoadStatus.ERROR, 0, fundingsData.extractException())
    }
    if (askBitTickersData.isException) {
        return ExchangesSnapshot(LoadStatus.ERROR, 0, askBitTickersData.extractException())
    }
    if (fundingsData.getOrNull().isNullOrEmpty() && askBitTickersData.getOrNull().isNullOrEmpty()) {
        return ExchangesSnapshot(LoadStatus.LOADING, fundingsData.extractTimestampOrNull() ?: 0)
    }

    val tokenList = if ((fundingsData.getOrNull()?.size ?: 0) > (askBitTickersData.getOrNull()?.size
            ?: 0)
    ) {
        fundingsData.getOrNull()!!.map { it.token }
    } else {
        askBitTickersData.getOrNull()!!.map { it.token }
    }
    val askBidTickerByToken =
        askBitTickersData.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingByToken = fundingsData.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingTimeRateByToken =
        fundingTimeRateListData.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val volumeTradeByToken = volumesTradeData.getOrNull()?.firstByKeyIndex { it.token } ?: emptyMap()
    val fundingHistoryByToken = binanceFundingHistoryDataList.firstByKeyIndex { it.token }

    val result = tokenList.mapNotNull { token ->
        try {
            val askBidTicker = askBidTickerByToken[token]
            if (askBidTicker == null) {
                return@mapNotNull null
            }

            val fundingData = fundingByToken[token]
            val fundingTimeRateData = fundingTimeRateByToken[token]
            val volumeTradeData = volumeTradeByToken[token]
            val futureFundingHistoryData = fundingHistoryByToken[token]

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

                is Data.NotInitialized -> {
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
            when (fundingsData) {
                is Data.Error -> {
                    val ex = fundingsData.extractException()
                    fundingFeeValue = Float.NaN
                    fundingFeeStatus = LoadStatus.ERROR
                    fundingFeeError = ex
                    fundingClockValue = Long.MIN_VALUE
                    fundingClockStatus = LoadStatus.ERROR
                    fundingClockError = ex
                }

                is Data.Loading -> {
                    fundingFeeValue = fundingData?.fundingFee.orNaN()
                    fundingFeeStatus = LoadStatus.LOADING
                    fundingClockValue = fundingData?.fundingClock.orMinValue()
                    fundingClockStatus = LoadStatus.LOADING
                }

                is Data.Success -> {
                    fundingFeeValue = fundingData!!.fundingFee.orNaN()
                    fundingFeeStatus = LoadStatus.SUCCESS
                    fundingClockValue = fundingData.fundingClock.orMinValue()
                    fundingClockStatus = LoadStatus.SUCCESS
                }

                is Data.NotInitialized -> {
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
            when (fundingTimeRateListData) {
                is Data.Error -> {
                    fundingTimeRateValue = Long.MIN_VALUE
                    fundingTimeRateStatus = LoadStatus.ERROR
                    fundingTimeRateTs = 0L
                    fundingTimeRateError = fundingTimeRateListData.extractException()
                }

                is Data.Loading -> {
                    fundingTimeRateValue = fundingTimeRateData?.fundingTimeRate.orMinValue()
                    fundingTimeRateStatus = LoadStatus.LOADING
                    fundingTimeRateTs = fundingTimeRateListData.extractTimestamp()
                }

                is Data.Success -> {
                    if (fundingTimeRateData == null) {
                        fundingTimeRateValue = Long.MIN_VALUE
                        fundingTimeRateStatus = LoadStatus.LOADING
                        fundingTimeRateTs = fundingTimeRateListData.extractTimestamp()
                    } else {
                        fundingTimeRateValue = fundingTimeRateData.fundingTimeRate
                        fundingTimeRateStatus = LoadStatus.SUCCESS
                        fundingTimeRateTs = fundingTimeRateListData.extractTimestamp()
                    }
                }

                is Data.NotInitialized -> {
                    fundingTimeRateValue = Long.MIN_VALUE
                    fundingTimeRateStatus = LoadStatus.LOADING
                    fundingTimeRateTs = currentTimestamp
                }
            }

            val fundingPeriodHistory = convertToFundingPeriodHistoryBatch(
                data = futureFundingHistoryData,
                currentTimestamp = currentTimestamp
            )
            val exchange = Exchange(
                exchangeName = ExchangeName.Binance,
                token = token,
                status = LoadStatus.SUCCESS,
                ask1 = askBidTicker.lowestAsk.orNaN(),
                ask1Status = LoadStatus.SUCCESS,
                bid1 = askBidTicker.highestBid.orNaN(),
                bid1Status = LoadStatus.SUCCESS,
                amountTrade24 = amountTrade24Value,
                amountTrade24Status = amountTrade24Status,
                amountTrade24Error = amountTrade24Error,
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


    return ExchangesSnapshot(
        status = LoadStatus.SUCCESS,
        timestamp = min(
            fundingsData.extractTimestampOrNull() ?: 0,
            askBitTickersData.extractTimestampOrNull() ?: 0,
        ),
        exchanges = result
    )
}
