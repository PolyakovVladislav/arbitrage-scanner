package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFundingTimeRateData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.AsterVolumeTradeData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.aster.KLineData
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AsterDataSource {
    val fundingDataState: StateFlow<Data<List<AsterFundingData>>>
    val askBidTickerDataState: StateFlow<Data<List<AsterFutureAskBidTicker>>>
    val futureVolumesTradeDataState: StateFlow<Data<List<AsterVolumeTradeData>>>
    val fundingTimeRateDataState: StateFlow<Data<List<AsterFundingTimeRateData>>>
    val futuresLimitsState: StateFlow<Data<List<Data<AsterFutureLimitData>>>>

    suspend fun fetchFuturesFunding()
    suspend fun fetchAskBidTickers()
    suspend fun fetchFuturesVolumesTrade()
    suspend fun fetchFundingTimeRate()

    suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        limit: Int,
        startTime: Long? = null,
        endTime: Long? = null
    ): Data<List<KLineData>>

    suspend fun getFuturesOrderBookFlow(
        token: String,
        limit: Int
    ): Flow<OrderBookSnapshot>

    suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int? = null
    ): Data<FundingHistory>
}
