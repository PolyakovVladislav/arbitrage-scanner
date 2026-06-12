package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import kotlinx.coroutines.flow.Flow

interface CacheRepository {

    suspend fun getCachedFundingHistory(): DataResult<List<FundingHistory>>

    fun getFundingHistoryFlow(token: String, exchangeName: ExchangeName): Flow<FundingHistory?>

    suspend fun syncFundingHistory(): DataResult<Unit>
    suspend fun cleanOldFundingHistoryData(allowedAge: Long)
}