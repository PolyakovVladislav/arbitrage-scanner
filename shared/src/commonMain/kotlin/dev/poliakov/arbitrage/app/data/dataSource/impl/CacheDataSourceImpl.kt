package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataSource.CacheDataSource
import dev.poliakov.arbitrage.app.di.DBFlowOptimizationConfig
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

class CacheDataSourceImpl(
    private val fundingsHistoryDao: FundingsHistoryDao,
    scope: CoroutineScope,
    private val dbFlowOptimizationConfig: DBFlowOptimizationConfig
) : CacheDataSource {

    override val fundingHistoryFlow = MutableSharedFlow<List<FundingHistory>>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    init {
        scope.launch {
            fundingsHistoryDao.changesFlow
                .onStart { emit(Unit) }
                .let {
                    if (dbFlowOptimizationConfig.databaseFlowSampleIntervalMs > 0) {
                        it.sample(dbFlowOptimizationConfig.databaseFlowSampleIntervalMs)
                    } else {
                        it
                    }
                }
                .collect {
                    fundingHistoryFlow.emit(fundingsHistoryDao.getAll())
                }
        }
    }

    override suspend fun getFundingHistoryList(): List<FundingHistory> {
        return fundingsHistoryDao.getAll()
    }

    override suspend fun insertFundingList(list: List<FundingHistory>) {
        list.forEach { history ->
            fundingsHistoryDao.insertItems(
                exchangeName = history.exchangeName.name,
                token = history.token,
                items = history.list
            )
            fundingsHistoryDao.upsertMeta(
                exchangeName = history.exchangeName.name,
                token = history.token,
                updateTimestamp = history.updateTimestamp,
                earliestSettleTimeSeen = history.earliestSettleTimeSeen,
                isEarliestSettleTimeInitial = history.isEarliestSettleTimeInitial
            )
        }
    }

    override suspend fun cleanOldFundingHistoryData(allowedAge: Long) {
        val cutoff = getCurrentTimestamp() - allowedAge
        fundingsHistoryDao.deleteOldItems(cutoff)
        fundingsHistoryDao.deleteMetaWithNoItems()
    }
}
