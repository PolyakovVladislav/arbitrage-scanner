package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFundingTimeRateData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.BinanceVolumeTradeData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.binance.KLineData
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface BinanceDataSource {

    val fundingDataState: StateFlow<Data<List<BinanceFundingData>>>
    val futureAskBitTickersDataState: StateFlow<Data<List<BinanceFutureAskBidTicker>>>
    val futureVolumesTradeDataState: StateFlow<Data<List<BinanceVolumeTradeData>>>
    val futureFundingTimeRateDataState: StateFlow<Data<List<BinanceFundingTimeRateData>>>

    suspend fun fetchAndSetLimits()
    suspend fun fetchFuturesMarketData()
    suspend fun fetchFuturesAskBidTickers()
    suspend fun fetchFuturesVolumesTrade()
    suspend fun fetchFundingTimeRate()
    suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        startTime: Long,
        endTime: Long,
        limit: Int
    ): Data<FundingHistory>

    suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        limit: Int,
        startTime: Long? = null,
        endTime: Long? = null
    ): Data<List<KLineData>>

    suspend fun getFuturesOrderBookFlow(
        symbol: String,
        limit: Int
    ): Flow<OrderBookSnapshot>

    suspend fun cleanOldFundingsHistoryData(allowedAge: Long)
}


