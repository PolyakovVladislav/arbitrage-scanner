package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LBankFutureData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LBankKLineData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LbankFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank.LbankHistoryPageData
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LBankDataSource {

    var apiMistakes: List<Pair<String, String>>

    val futuresState: StateFlow<Data<List<Data<LBankFutureData>>>>
    val futuresLimitsState: StateFlow<Data<List<Data<LbankFutureLimitData>>>>

    suspend fun fetchExchangeRates()
    suspend fun fetchAllLimits(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>,
    )

    suspend fun fetchLimits(token: String, useCacheAllowedAge: Long)
    suspend fun getFuturesOrderBookFlow(token: String): Flow<OrderBookSnapshot>
    suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        startTime: Long? = null
    ): Data<List<LBankKLineData>>

    suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        startTime: Long,
        endTime: Long,
        pageSize: Int,
        pageNo: Int
    ): Data<LbankHistoryPageData>

    suspend fun cleanOldFundingsHistoryData(allowedAge: Long)
    suspend fun cleanOldLimitsData(allowedAge: Long)
}


