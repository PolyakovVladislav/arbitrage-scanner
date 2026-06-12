package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.KLine
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface MexcRepository {

    val exchangeFlow: StateFlow<ExchangesSnapshot>

    suspend fun fetchPricesAndFundings(): DataResult<Unit>
    suspend fun fetchLimits(): DataResult<Unit>
    suspend fun fetchFundingsTimeRate(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>
    ): DataResult<Unit>

    suspend fun fetchFundingTimeRate(token: String, useCacheAllowedAge: Long): DataResult<Unit>
    suspend fun fetchFundingHistory(token: String, historyAge: Long): DataResult<Unit>
    suspend fun cleanOldFundingHistory(allowedAge: Long)

    suspend fun getOrderBookFlow(token: String, limit: Int): Flow<OrderBookSnapshot>

    suspend fun getKlineData(
        token: String,
        startTime: Long,
        endTime: Long,
        interval: Interval
    ): DataResult<List<KLine>>

    suspend fun cleanOldFundingData(allowedAge: Long): DataResult<Unit>
}