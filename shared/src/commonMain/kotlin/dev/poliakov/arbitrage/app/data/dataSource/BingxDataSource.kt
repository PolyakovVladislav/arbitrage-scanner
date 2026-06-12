package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFutureAskBidTicker
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.BingxFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.bingx.KLineData
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface BingxDataSource {
    val fundingDataState: StateFlow<Data<List<BingxFundingData>>>
    val askBidTickerDataState: StateFlow<Data<List<BingxFutureAskBidTicker>>>
    val futuresLimitsState: StateFlow<Data<List<Data<BingxFutureLimitData>>>>

    suspend fun hasTradeApiCredentials(): Boolean

    suspend fun fetchFuturesFunding()

    suspend fun fetchAskBidTickers()

    suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        limit: Int,
        startTime: Long? = null,
        endTime: Long? = null
    ): Data<List<KLineData>>

    suspend fun fetchAllLimits(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>,
    )

    suspend fun fetchLimits(token: String, useCacheAllowedAge: Long)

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


