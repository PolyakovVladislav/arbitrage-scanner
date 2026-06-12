package dev.poliakov.arbitrage.app.data.dataBase.dao.impl

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.poliakov.arbitrage.app.data.dataBase.AppDatabase
import dev.poliakov.arbitrage.app.data.dataBase.dao.LimitsCacheDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.LimitsCacheEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LimitsCacheDaoImpl(
    private val database: AppDatabase
) : LimitsCacheDao {

    private fun mapRow(
        id: Long,
        token: String,
        exchangeName: String,
        limitLong: Double,
        limitShort: Double,
        timestamp: Long
    ): LimitsCacheEntity {
        return LimitsCacheEntity(
            id = id.toInt(),
            token = token,
            exchangeName = exchangeName,
            limitLong = limitLong,
            limitShort = limitShort,
            timestamp = timestamp
        )
    }

    override suspend fun insert(limit: LimitsCacheEntity) {
        database.limitsCacheQueries.insertLimitsCache(
            id = if (limit.id == 0) null else limit.id.toLong(),
            token = limit.token,
            exchangeName = limit.exchangeName,
            limitLong = limit.limitLong,
            limitShort = limit.limitShort,
            timestamp = limit.timestamp
        )
    }

    override suspend fun insertAll(limits: List<LimitsCacheEntity>) {
        database.database.transaction {
            limits.forEach { limit ->
                database.limitsCacheQueries.insertLimitsCache(
                    id = if (limit.id == 0) null else limit.id.toLong(),
                    token = limit.token,
                    exchangeName = limit.exchangeName,
                    limitLong = limit.limitLong,
                    limitShort = limit.limitShort,
                    timestamp = limit.timestamp
                )
            }
        }
    }

    override fun getAll(): Flow<List<LimitsCacheEntity>> {
        return database.limitsCacheQueries
            .getAllLimitsCache()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.limitLong,
                        row.limitShort,
                        row.timestamp
                    )
                }
            }
    }

    override fun getByToken(token: String): Flow<List<LimitsCacheEntity>> {
        return database.limitsCacheQueries
            .getLimitsCacheByToken(token)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.limitLong,
                        row.limitShort,
                        row.timestamp
                    )
                }
            }
    }

    override fun getByExchange(exchangeName: String): Flow<List<LimitsCacheEntity>> {
        return database.limitsCacheQueries
            .getLimitsCacheByExchange(exchangeName)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.limitLong,
                        row.limitShort,
                        row.timestamp
                    )
                }
            }
    }

    override fun getByTokenAndExchange(
        token: String,
        exchangeName: String
    ): Flow<List<LimitsCacheEntity>> {
        return database.limitsCacheQueries
            .getLimitsCacheByTokenAndExchange(token, exchangeName)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.limitLong,
                        row.limitShort,
                        row.timestamp
                    )
                }
            }
    }

    override suspend fun clear() {
        database.limitsCacheQueries.clearLimitsCache()
    }

    override suspend fun deleteByIds(ids: List<Int>) {
        database.limitsCacheQueries.deleteLimitsCacheByIds(ids.map { it.toLong() })
    }
}




