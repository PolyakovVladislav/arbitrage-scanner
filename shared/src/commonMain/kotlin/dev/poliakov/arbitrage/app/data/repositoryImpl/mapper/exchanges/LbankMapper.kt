package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LBankFutureData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LbankFutureLimitData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convertToFundingPeriodHistoryBatch
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orMinValue
import dev.poliakov.arbitrage.app.domain.models.exchange.orNaN

private const val tag = "convertLbankData"

fun convertLbankData(
    lBankFutureData: Data<List<Data<LBankFutureData>>>,
    lbankFutureFundingHistoryDataList: List<FundingHistory>,
    limitDataList: Data<List<Data<LbankFutureLimitData>>>
): ExchangesSnapshot {
    val currentTimestamp = System.currentTimeMillis()
    return if (lBankFutureData.isException) {
        ExchangesSnapshot(LoadStatus.ERROR, 0, lBankFutureData.extractException())
    } else if (lBankFutureData.isLoading || lBankFutureData.isSuccess) {
        val fundingHistoryByToken = lbankFutureFundingHistoryDataList.firstByKeyIndex { it.token }
        val limitByToken =
            limitDataList.getOrNull()?.firstByKeyIndex { it.getOrNull()?.token } ?: emptyMap()
        val result = lBankFutureData
            .getOrNull()!!
            .filterNot { it is Data.NotInitialized }
            .map { itemResult ->
                when (itemResult) {
                    is Data.Error -> {
                        return ExchangesSnapshot(LoadStatus.ERROR, 0, itemResult.exception)
                    }

                    is Data.Loading, is Data.Success -> {
                        val item = itemResult.getOrNull()
                            ?: throw IllegalStateException("Data can't be null")
                        val futureFundingHistoryData = fundingHistoryByToken[item.token]
                        val fundingPeriodHistory = convertToFundingPeriodHistoryBatch(
                            data = futureFundingHistoryData,
                            currentTimestamp = currentTimestamp
                        )

                        val limitLongVal: Double
                        val limitShortVal: Double
                        val limitStatus: Byte
                        var limitError: Throwable? = null
                        if (limitDataList.isException) {
                            limitLongVal = Double.NaN
                            limitShortVal = Double.NaN
                            limitStatus = LoadStatus.ERROR
                            limitError = limitDataList.extractException()
                        } else {
                            when (val limitData = limitByToken[item.token]) {
                                is Data.Error -> {
                                    limitLongVal = Double.NaN
                                    limitShortVal = Double.NaN
                                    limitStatus = LoadStatus.ERROR
                                    limitError = limitData.extractException()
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

                                Data.NotInitialized, null -> {
                                    limitLongVal = Double.NaN
                                    limitShortVal = Double.NaN
                                    limitStatus = LoadStatus.LOADING
                                }
                            }
                        }

                        val ts = itemResult.extractTimestamp()
                        val itemStatus: Byte = when (itemResult) {
                            is Data.Loading -> LoadStatus.LOADING
                            is Data.Success -> LoadStatus.SUCCESS
                            else -> throw IllegalStateException("Data can be only Loading or Success")
                        }
                        Exchange(
                            exchangeName = ExchangeName.LBank,
                            token = item.token,
                            status = itemStatus,
                            ask1 = item.lastPrice.orNaN(),
                            ask1Status = LoadStatus.SUCCESS,
                            bid1 = item.lastPrice.orNaN(),
                            bid1Status = LoadStatus.SUCCESS,
                            amountTrade24 = item.amountTrade24.orNaN(),
                            amountTrade24Status = LoadStatus.SUCCESS,
                            fundingFee = item.fundingFee.orNaN(),
                            fundingFeeStatus = LoadStatus.SUCCESS,
                            fundingClock = item.fundingClock.orMinValue(),
                            fundingClockStatus = LoadStatus.SUCCESS,
                            fundingTimeRate = item.fundingTimeRate.orMinValue(),
                            fundingTimeRateStatus = LoadStatus.SUCCESS,
                            fundingTimeRateTs = ts,
                            limitLong = limitLongVal,
                            limitLongStatus = limitStatus,
                            limitLongError = limitError,
                            limitShort = limitShortVal,
                            limitShortStatus = limitStatus,
                            limitShortError = limitError,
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

                    else -> {
                        throw IllegalStateException("Data can't be NotInitialized")
                    }
                }
            }
        ExchangesSnapshot(
            LoadStatus.SUCCESS,
            0,
            exchanges = result
        )
    } else {
        ExchangesSnapshot(
            LoadStatus.LOADING,
            currentTimestamp
        )
    }
}
