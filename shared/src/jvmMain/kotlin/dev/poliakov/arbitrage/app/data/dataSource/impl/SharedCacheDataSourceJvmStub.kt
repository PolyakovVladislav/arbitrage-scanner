package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.dataSource.SharedCacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.sharedData.SharedFundingHistory

class SharedCacheDataSourceJvmStub : SharedCacheDataSource {
    override suspend fun getFundingHistoryList(): List<SharedFundingHistory> = emptyList()

    override suspend fun uploadFundingHistoryList(list: List<SharedFundingHistory>) = Unit
}
