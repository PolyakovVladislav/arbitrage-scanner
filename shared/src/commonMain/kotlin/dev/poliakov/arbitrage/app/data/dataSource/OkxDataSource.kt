package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.KLineData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.OkxFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.okx.OkxFutureAskBidTicker
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface OkxDataSource {
    val fundingDataState: StateFlow<Data<List<Data<OkxFundingData>>>>
    val askBidTickerDataState: StateFlow<Data<List<OkxFutureAskBidTicker>>>

    suspend fun fetchFundings()

    suspend fun fetchFunding(token: String, useCacheAllowedAge: Long)

    suspend fun fetchAskBidTickers()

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

    suspend fun cleanOldFundingsData(allowedAge: Long)
}
