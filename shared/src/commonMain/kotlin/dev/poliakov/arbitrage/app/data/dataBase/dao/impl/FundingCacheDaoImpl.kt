package dev.poliakov.arbitrage.app.data.dataBase.dao.impl

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.poliakov.arbitrage.app.data.dataBase.AppDatabase
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingCacheDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.FundingCacheEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FundingCacheDaoImpl(
    private val database: AppDatabase
) : FundingCacheDao {

    private fun mapRow(
        id: Long,
        token: String,
        exchangeName: String,
        fundingRate: Double,
        fundingCycle: Long,
        nextSettleTime: Long,
        timestamp: Long
    ): FundingCacheEntity {
        return FundingCacheEntity(
            id = id.toInt(),
            token = token,
            exchangeName = exchangeName,
            fundingRate = fundingRate,
            fundingCycle = fundingCycle,
            nextSettleTime = nextSettleTime,
            timestamp = timestamp
        )
    }

    override suspend fun insert(funding: FundingCacheEntity) {
        database.fundingCacheQueries.insertFundingCache(
            id = if (funding.id == 0) null else funding.id.toLong(),
            token = funding.token,
            exchangeName = funding.exchangeName,
            fundingRate = funding.fundingRate,
            fundingCycle = funding.fundingCycle,
            nextSettleTime = funding.nextSettleTime,
            timestamp = funding.timestamp
        )
    }

    override suspend fun insertAll(fundings: List<FundingCacheEntity>) {
        database.database.transaction {
            fundings.forEach { funding ->
                database.fundingCacheQueries.insertFundingCache(
                    id = if (funding.id == 0) null else funding.id.toLong(),
                    token = funding.token,
                    exchangeName = funding.exchangeName,
                    fundingRate = funding.fundingRate,
                    fundingCycle = funding.fundingCycle,
                    nextSettleTime = funding.nextSettleTime,
                    timestamp = funding.timestamp
                )
            }
        }
    }

    override fun getAll(): Flow<List<FundingCacheEntity>> {
        return database.fundingCacheQueries
            .getAllFundingCache()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.fundingRate,
                        row.fundingCycle,
                        row.nextSettleTime,
                        row.timestamp
                    )
                }
            }
    }

    override fun getByToken(token: String): Flow<List<FundingCacheEntity>> {
        return database.fundingCacheQueries
            .getFundingCacheByToken(token)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.fundingRate,
                        row.fundingCycle,
                        row.nextSettleTime,
                        row.timestamp
                    )
                }
            }
    }

    override fun getByExchange(exchangeName: String): Flow<List<FundingCacheEntity>> {
        return database.fundingCacheQueries
            .getFundingCacheByExchange(exchangeName)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.fundingRate,
                        row.fundingCycle,
                        row.nextSettleTime,
                        row.timestamp
                    )
                }
            }
    }

    override fun getByTokenAndExchange(
        token: String,
        exchangeName: String
    ): Flow<List<FundingCacheEntity>> {
        return database.fundingCacheQueries
            .getFundingCacheByTokenAndExchange(token, exchangeName)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    mapRow(
                        row.id,
                        row.token,
                        row.exchangeName,
                        row.fundingRate,
                        row.fundingCycle,
                        row.nextSettleTime,
                        row.timestamp
                    )
                }
            }
    }

    override suspend fun clear() {
        database.fundingCacheQueries.clearFundingCache()
    }

    override suspend fun deleteByIds(ids: List<Int>) {
        database.fundingCacheQueries.deleteFundingCacheByIds(ids.map { it.toLong() })
    }
}




