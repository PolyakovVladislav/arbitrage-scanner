package dev.poliakov.arbitrage.app.data.dataBase.dao

import dev.poliakov.arbitrage.app.data.dataBase.entities.PinnedExchangePairEntity
import kotlinx.coroutines.flow.Flow

interface PinnedExchangePairsDao {

    fun getAllFlow(): Flow<List<PinnedExchangePairEntity>>

    suspend fun insert(entity: PinnedExchangePairEntity): Long

    suspend fun deleteById(id: Int)
}