package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.gate.GateFutureData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.gate.KLineData
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface GateDataSource {
    val futuresState: StateFlow<Data<List<Data<GateFutureData>>>>

    suspend fun fetchExchangeRates()
    suspend fun getFuturesOrderBookFlow(token: String, limit: Int): Flow<OrderBookSnapshot>
    suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        startTime: Long? = null,
        endTime: Long? = null
    ): Data<List<KLineData>>

    suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        startTime: Long,
        endTime: Long,
        limit: Int
    ): Data<FundingHistory>

    suspend fun cleanOldFundingsHistoryData(allowedAge: Long)
}


