package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import kotlinx.coroutines.flow.MutableSharedFlow

interface CacheDataSource {

    val fundingHistoryFlow: MutableSharedFlow<List<FundingHistory>>
    suspend fun getFundingHistoryList(): List<FundingHistory>

    suspend fun insertFundingList(list: List<FundingHistory>)
    suspend fun cleanOldFundingHistoryData(allowedAge: Long)
}


