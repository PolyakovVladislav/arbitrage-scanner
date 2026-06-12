package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.Data
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.IntervalData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFutureFundingData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFutureLimitData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcFuturePriceData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcHistoryPageData
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.mexc.MexcKLineData
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface MexcDataSource {

    var apiMistakes: List<Pair<String, String>>
    val futurePriceState: StateFlow<Data<List<Data<MexcFuturePriceData>>>>
    val futureFundingState: StateFlow<Data<List<Data<MexcFutureFundingData>>>>
    val futuresLimitDataState: StateFlow<Data<List<Data<MexcFutureLimitData>>>>

    suspend fun fetchPricesAndFundings()
    suspend fun fetchContractDetails()
    suspend fun fetchFundings(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>,
    )

    suspend fun fetchFunding(token: String, useCacheAllowedAge: Long)
    suspend fun getFuturesOrderBookFlow(token: String): Flow<OrderBookSnapshot>

    suspend fun getKlineData(
        token: String,
        interval: IntervalData,
        startTime: Long? = null,
        endTime: Long? = null
    ): Data<List<MexcKLineData>>

    suspend fun fetchAndStoreFundingHistoryData(
        token: String,
        pageNum: Int,
        pageSize: Int
    ): Data<MexcHistoryPageData>

    suspend fun cleanOldFundingsHistoryData(allowedAge: Long)

    suspend fun cleanOldFundingsData(allowedAge: Long)
}


