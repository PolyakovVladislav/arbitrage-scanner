package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.CacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.SharedCacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.ExchangeNameData
import dev.poliakov.arbitrage.app.data.dataSource.models.sharedData.SharedFundingHistory
import dev.poliakov.arbitrage.app.domain.CacheRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.utils.executeSafeWithLogging
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CacheRepositoryImpl(
    private val sharedCacheDataSource: SharedCacheDataSource,
    private val cacheDataSource: CacheDataSource,
) : CacheRepository {

    private val tag = "SharedRepository"

    private data class FundingHistoryKey(
        val token: String,
        val exchangeName: String
    )

    override suspend fun getCachedFundingHistory(): DataResult<List<FundingHistory>> {
        return executeSafeWithLogging(tag = tag) {
            cacheDataSource.getFundingHistoryList()
        }
    }

    override fun getFundingHistoryFlow(
        token: String,
        exchangeName: ExchangeName
    ): Flow<FundingHistory?> {
        return cacheDataSource.fundingHistoryFlow.map { list ->
            list.find { it.token == token && it.exchangeName.name == exchangeName.name }
        }
    }

    override suspend fun syncFundingHistory(): DataResult<Unit> {
        return executeSafeWithLogging(tag = tag) {
            logDebug(tag) { "Loading shared data" }
            val sharedData = sharedCacheDataSource.getFundingHistoryList()
            logDebug(tag) { "Shared data loaded" }

            logDebug(tag) { "Loading cache data" }
            val cacheData = cacheDataSource.getFundingHistoryList()
            logDebug(tag) { "Cache data loaded" }
            val sharedByKey = HashMap<FundingHistoryKey, SharedFundingHistory>(sharedData.size)
            sharedData.forEach { shared ->
                val key = FundingHistoryKey(shared.token, shared.exchangeName!!.name)
                if (sharedByKey.containsKey(key).not()) {
                    sharedByKey[key] = shared
                }
            }
            val cacheByKey = HashMap<FundingHistoryKey, FundingHistory>(cacheData.size)
            cacheData.forEach { cache ->
                val key = FundingHistoryKey(cache.token, cache.exchangeName.name)
                if (cacheByKey.containsKey(key).not()) {
                    cacheByKey[key] = cache
                }
            }

            logDebug(tag) { "cacheToShared" }
            val cacheToShared = cacheData.filter { cache ->
                val sharedItem = sharedByKey[FundingHistoryKey(cache.token, cache.exchangeName.name)]
                sharedItem == null || sharedItem.updateTimestamp < cache.updateTimestamp
            }

            logDebug(tag) { "sharedToCache" }
            val sharedToCache = sharedData.filter { shared ->
                val cacheItem = cacheByKey[FundingHistoryKey(shared.token, shared.exchangeName!!.name)]

                cacheItem == null || cacheItem.updateTimestamp < shared.updateTimestamp
            }

            logDebug(tag) { "insertFundingList. Size = ${sharedToCache.size}" }
            cacheDataSource.insertFundingList(
                sharedToCache.map {
                    FundingHistory(
                        id = 0,
                        token = it.token,
                        exchangeName = ExchangeName.valueOf(it.exchangeName!!.name),
                        list = it.list.map { fundingItem ->
                            FundingHistory.Funding(
                                cycle = fundingItem.cycle,
                                rate = fundingItem.rate,
                                settleTime = fundingItem.settleTime
                            )
                        },
                        updateTimestamp = it.updateTimestamp,
                        earliestSettleTimeSeen = it.earliestSettleTimeSeen,
                        isEarliestSettleTimeInitial = it.isEarliestSettleTimeInitial
                    )
                }
            )

            logDebug(tag) { "uploadFundingHistoryList. Size = ${cacheToShared.size}" }
            sharedCacheDataSource.uploadFundingHistoryList(
                cacheToShared.map {
                    SharedFundingHistory(
                        token = it.token,
                        exchangeName = ExchangeNameData.valueOf(it.exchangeName.name),
                        list = it.list.map { fundingItem ->
                            SharedFundingHistory.Funding(
                                cycle = fundingItem.cycle,
                                rate = fundingItem.rate,
                                settleTime = fundingItem.settleTime
                            )
                        },
                        updateTimestamp = it.updateTimestamp,
                        earliestSettleTimeSeen = it.earliestSettleTimeSeen,
                        isEarliestSettleTimeInitial = it.isEarliestSettleTimeInitial
                    )
                }
            )
            logDebug(tag) { "finish" }
        }
    }

    override suspend fun cleanOldFundingHistoryData(allowedAge: Long) {
        cacheDataSource.cleanOldFundingHistoryData(allowedAge)
    }
}
