package dev.poliakov.arbitrage.app.data.dataBase.dao

import dev.poliakov.arbitrage.app.data.dataBase.entities.AlarmTriggeredRecordEntity
import kotlinx.coroutines.flow.Flow

interface AlarmTriggeredRecordsDao {

    suspend fun insert(record: AlarmTriggeredRecordEntity)

    fun getAllRecordsFlow(): Flow<List<AlarmTriggeredRecordEntity>>

    suspend fun deleteById(id: Int)
}