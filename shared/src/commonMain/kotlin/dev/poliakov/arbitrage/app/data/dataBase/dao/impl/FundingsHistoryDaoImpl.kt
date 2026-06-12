package dev.poliakov.arbitrage.app.data.dataBase.dao.impl

import dev.poliakov.arbitrage.app.data.dataBase.AppDatabase
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingHistoryMeta
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext

class FundingsHistoryDaoImpl(
    private val database: AppDatabase
) : FundingsHistoryDao {

    private val _changesFlow = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val changesFlow: SharedFlow<Unit> = _changesFlow.asSharedFlow()

    override suspend fun insertItems(
        exchangeName: String,
        token: String,
        items: List<FundingHistory.Funding>
    ) {
        withContext(Dispatchers.IO) {
            database.database.transaction {
                items.forEach { item ->
                    database.fundingsHistoryQueries.insertItem(
                        exchangeName = exchangeName,
                        token = token,
                        settleTime = item.settleTime,
                        cycle = item.cycle,
                        rate = item.rate.toDouble()
                    )
                }
            }
        }
        _changesFlow.tryEmit(Unit)
    }

    override suspend fun upsertMeta(
        exchangeName: String,
        token: String,
        updateTimestamp: Long,
        earliestSettleTimeSeen: Long?,
        isEarliestSettleTimeInitial: Boolean
    ) {
        withContext(Dispatchers.IO) {
            database.fundingsHistoryQueries.upsertMeta(
                exchangeName = exchangeName,
                token = token,
                updateTimestamp = updateTimestamp,
                earliestSettleTimeSeen = earliestSettleTimeSeen,
                isEarliestSettleTimeInitial = if (isEarliestSettleTimeInitial) 1L else 0L
            )
        }
        _changesFlow.tryEmit(Unit)
    }

    override suspend fun getMeta(exchangeName: String, token: String): FundingHistoryMeta? {
        return withContext(Dispatchers.IO) {
            database.fundingsHistoryQueries
                .getMeta(exchangeName, token)
                .executeAsOneOrNull()
                ?.let { row ->
                    FundingHistoryMeta(
                        id = row.id.toInt(),
                        updateTimestamp = row.updateTimestamp,
                        earliestSettleTimeSeen = row.earliestSettleTimeSeen,
                        isEarliestSettleTimeInitial = row.isEarliestSettleTimeInitial != 0L
                    )
                }
        }
    }

    override suspend fun getAll(): List<FundingHistory> {
        return withContext(Dispatchers.IO) {
            val metaRows = database.fundingsHistoryQueries.getAllMeta().executeAsList()
            val itemRows = database.fundingsHistoryQueries.getAllItems().executeAsList()
            val itemsByKey = itemRows.groupBy { it.exchangeName to it.token }
            metaRows.map { meta ->
                val items = itemsByKey[meta.exchangeName to meta.token].orEmpty()
                FundingHistory(
                    id = meta.id.toInt(),
                    exchangeName = ExchangeName.valueOf(meta.exchangeName),
                    token = meta.token,
                    list = items.map { item ->
                        FundingHistory.Funding(
                            cycle = item.cycle,
                            rate = item.rate.toFloat(),
                            settleTime = item.settleTime
                        )
                    },
                    updateTimestamp = meta.updateTimestamp,
                    earliestSettleTimeSeen = meta.earliestSettleTimeSeen,
                    isEarliestSettleTimeInitial = meta.isEarliestSettleTimeInitial != 0L
                )
            }
        }
    }

    override suspend fun deleteAll() {
        withContext(Dispatchers.IO) {
            database.fundingsHistoryQueries.deleteAllItems()
            database.fundingsHistoryQueries.deleteAllMeta()
        }
        _changesFlow.tryEmit(Unit)
    }

    override suspend fun deleteOldItems(cutoffSettleTime: Long) {
        withContext(Dispatchers.IO) {
            database.fundingsHistoryQueries.deleteOldItems(cutoffSettleTime)
        }
        _changesFlow.tryEmit(Unit)
    }

    override suspend fun deleteOldItemsForExchange(exchangeName: String, cutoffSettleTime: Long) {
        withContext(Dispatchers.IO) {
            database.fundingsHistoryQueries.deleteOldItemsForExchange(
                exchangeName,
                cutoffSettleTime
            )
        }
        _changesFlow.tryEmit(Unit)
    }

    override suspend fun deleteMetaWithNoItems() {
        withContext(Dispatchers.IO) {
            database.fundingsHistoryQueries.deleteMetaWithNoItems()
        }
        _changesFlow.tryEmit(Unit)
    }
}
