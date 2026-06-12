package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.KLine
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LBankRepository {

    val exchangeFlow: StateFlow<ExchangesSnapshot>

    suspend fun fetchPricesAndFundings(): DataResult<Unit>
    suspend fun fetchLimits(
        useCacheAllowedAge: Long,
        useCacheAllowedAndUpdateAge: Long,
        priorityTokens: List<String>
    ): DataResult<Unit>

    suspend fun fetchLimits(token: String, useCacheAllowedAge: Long): DataResult<Unit>
    suspend fun fetchFundingHistory(token: String, historyAge: Long): DataResult<Unit>
    suspend fun cleanOldFundingHistory(allowedAge: Long): DataResult<Unit>

    suspend fun getOrderBookFlow(token: String, limit: Int): Flow<OrderBookSnapshot>

    suspend fun getKlineData(
        token: String,
        startTime: Long,
        endTime: Long,
        interval: Interval
    ): DataResult<List<KLine>>

    suspend fun cleanOldLimitsData(allowedAge: Long): DataResult<Unit>
}