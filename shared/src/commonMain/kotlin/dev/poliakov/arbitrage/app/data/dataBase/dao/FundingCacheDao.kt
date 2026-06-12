package dev.poliakov.arbitrage.app.data.dataBase.dao

import dev.poliakov.arbitrage.app.data.dataBase.entities.FundingCacheEntity
import kotlinx.coroutines.flow.Flow

interface FundingCacheDao {

    suspend fun insert(funding: FundingCacheEntity)

    suspend fun insertAll(fundings: List<FundingCacheEntity>)

    fun getAll(): Flow<List<FundingCacheEntity>>

    fun getByToken(token: String): Flow<List<FundingCacheEntity>>

    fun getByExchange(exchangeName: String): Flow<List<FundingCacheEntity>>

    fun getByTokenAndExchange(token: String, exchangeName: String): Flow<List<FundingCacheEntity>>

    suspend fun clear()

    suspend fun deleteByIds(ids: List<Int>)
}