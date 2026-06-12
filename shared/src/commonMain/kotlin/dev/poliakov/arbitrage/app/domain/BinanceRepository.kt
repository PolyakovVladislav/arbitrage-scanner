package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangesSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.KLine
import dev.poliakov.arbitrage.app.domain.models.exchange.orderBook.OrderBookSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface BinanceRepository {

    val exchangeFlow: StateFlow<ExchangesSnapshot>

    suspend fun fetchFutures(
        allowedFuturesVolumeTradeDataAge: Long,
        allowedFutureFundingTimeRateDataAge: Long
    )

    suspend fun fetchFundingHistory(token: String, historyAge: Long): DataResult<Unit>
    suspend fun cleanOldFundingHistory(allowedAge: Long): DataResult<Unit>

    suspend fun getOrderBookFlow(token: String, limit: Int): Flow<OrderBookSnapshot>

    suspend fun getKlineData(
        token: String,
        startTime: Long,
        endTime: Long,
        interval: Interval
    ): DataResult<List<KLine>>
}