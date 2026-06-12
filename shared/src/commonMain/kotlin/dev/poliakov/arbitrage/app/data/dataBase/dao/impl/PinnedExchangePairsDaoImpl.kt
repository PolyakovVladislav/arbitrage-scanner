package dev.poliakov.arbitrage.app.data.dataBase.dao.impl

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.poliakov.arbitrage.app.data.dataBase.AppDatabase
import dev.poliakov.arbitrage.app.data.dataBase.dao.PinnedExchangePairsDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.PinnedExchangePairEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PinnedExchangePairsDaoImpl(
    private val database: AppDatabase
) : PinnedExchangePairsDao {

    override fun getAllFlow(): Flow<List<PinnedExchangePairEntity>> {
        return database.pinnedExchangePairQueries
            .getAllPinnedExchangePairs()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    PinnedExchangePairEntity(
                        id = row.id.toInt(),
                        token = row.token,
                        exchangeName1 = row.exchangeName1,
                        positionTypeExchange1 = row.positionTypeExchange1,
                        exchangeName2 = row.exchangeName2,
                        positionTypeExchange2 = row.positionTypeExchange2
                    )
                }
            }
    }

    override suspend fun insert(entity: PinnedExchangePairEntity): Long {
        database.pinnedExchangePairQueries.insertPinnedExchangePair(
            id = if (entity.id == 0) null else entity.id.toLong(),
            token = entity.token,
            exchangeName1 = entity.exchangeName1,
            positionTypeExchange1 = entity.positionTypeExchange1,
            exchangeName2 = entity.exchangeName2,
            positionTypeExchange2 = entity.positionTypeExchange2
        )
        // Get the last inserted row ID
        return database.pinnedExchangePairQueries.lastInsertRowId()
            .executeAsOne()
    }

    override suspend fun deleteById(id: Int) {
        database.pinnedExchangePairQueries.deletePinnedExchangePairById(id.toLong())
    }
}

