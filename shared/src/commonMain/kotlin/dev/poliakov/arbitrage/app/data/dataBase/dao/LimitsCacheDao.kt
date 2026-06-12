package dev.poliakov.arbitrage.app.data.dataBase.dao

import dev.poliakov.arbitrage.app.data.dataBase.entities.LimitsCacheEntity
import kotlinx.coroutines.flow.Flow

interface LimitsCacheDao {

    suspend fun insert(limit: LimitsCacheEntity)

    suspend fun insertAll(limits: List<LimitsCacheEntity>)

    fun getAll(): Flow<List<LimitsCacheEntity>>

    fun getByToken(token: String): Flow<List<LimitsCacheEntity>>

    fun getByExchange(exchangeName: String): Flow<List<LimitsCacheEntity>>

    fun getByTokenAndExchange(token: String, exchangeName: String): Flow<List<LimitsCacheEntity>>

    suspend fun clear()

    suspend fun deleteByIds(ids: List<Int>)
}