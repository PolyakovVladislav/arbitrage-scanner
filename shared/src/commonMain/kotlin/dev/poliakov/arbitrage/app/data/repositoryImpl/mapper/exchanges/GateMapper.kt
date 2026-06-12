package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.gate.GateFutureData
import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.convertToFundingPeriodHistoryBatch
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orMinValue
import dev.poliakov.arbitrage.app.domain.models.exchange.orNaN

private const val tag = "convertLbankData"

fun convertGateData(
    gateFuturePriceData: Data<List<Data<GateFutureData>>>,
    gateFutureFundingHistoryDataList: List<FundingHistory>
): ExchangesSnapshot {
    val currentTimestamp = System.currentTimeMillis()
    return if (gateFuturePriceData.isException) {
        ExchangesSnapshot(LoadStatus.ERROR, 0, gateFuturePriceData.extractException())
    } else if (gateFuturePriceData.isLoading || gateFuturePriceData.isSuccess) {
        val fundingHistoryByToken = gateFutureFundingHistoryDataList.firstByKeyIndex { it.token }
        val result = gateFuturePriceData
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
                        val ts = itemResult.extractTimestamp()
                        val itemStatus: Byte = when (itemResult) {
                            is Data.Loading -> LoadStatus.LOADING
                            is Data.Success -> LoadStatus.SUCCESS
                            else -> throw IllegalStateException("Data can be only Loading or Success")
                        }
                        Exchange(
                            exchangeName = ExchangeName.Gate,
                            token = item.token,
                            status = itemStatus,
                            ask1 = item.lowestAsk.orNaN(),
                            ask1Status = LoadStatus.SUCCESS,
                            bid1 = item.highestBid.orNaN(),
                            bid1Status = LoadStatus.SUCCESS,
                            amountTrade24 = item.amountTrade24.orNaN(),
                            amountTrade24Status = LoadStatus.SUCCESS,
                            limitLong = Double.NaN,
                            limitLongStatus = LoadStatus.SUCCESS,
                            limitShort = Double.NaN,
                            limitShortStatus = LoadStatus.SUCCESS,
                            fundingFee = item.fundingFee.orNaN(),
                            fundingFeeStatus = LoadStatus.SUCCESS,
                            fundingClock = item.fundingClock.orMinValue(),
                            fundingClockStatus = LoadStatus.SUCCESS,
                            fundingTimeRate = item.fundingTimeRate.orMinValue(),
                            fundingTimeRateStatus = LoadStatus.SUCCESS,
                            fundingTimeRateTs = ts,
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
