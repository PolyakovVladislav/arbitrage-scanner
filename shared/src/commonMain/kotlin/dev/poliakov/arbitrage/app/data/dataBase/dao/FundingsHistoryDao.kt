package dev.poliakov.arbitrage.app.data.dataBase.dao

import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import kotlinx.coroutines.flow.SharedFlow

data class FundingHistoryMeta(
    val id: Int,
    val updateTimestamp: Long,
    val earliestSettleTimeSeen: Long?,
    val isEarliestSettleTimeInitial: Boolean
)

interface FundingsHistoryDao {

    val changesFlow: SharedFlow<Unit>

    suspend fun insertItems(
        exchangeName: String,
        token: String,
        items: List<FundingHistory.Funding>
    )

    suspend fun upsertMeta(
        exchangeName: String,
        token: String,
        updateTimestamp: Long,
        earliestSettleTimeSeen: Long?,
        isEarliestSettleTimeInitial: Boolean
    )

    suspend fun getMeta(exchangeName: String, token: String): FundingHistoryMeta?

    suspend fun getAll(): List<FundingHistory>

    suspend fun deleteAll()

    suspend fun deleteOldItems(cutoffSettleTime: Long)

    suspend fun deleteOldItemsForExchange(exchangeName: String, cutoffSettleTime: Long)

    suspend fun deleteMetaWithNoItems()
}
