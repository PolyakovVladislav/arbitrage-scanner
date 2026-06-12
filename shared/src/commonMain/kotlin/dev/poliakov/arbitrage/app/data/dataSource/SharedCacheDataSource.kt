package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.sharedData.SharedFundingHistory

interface SharedCacheDataSource {

    suspend fun getFundingHistoryList(): List<SharedFundingHistory>

    suspend fun uploadFundingHistoryList(list: List<SharedFundingHistory>)
}


