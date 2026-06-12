package dev.poliakov.arbitrage.app.data.dataBase.dao

import dev.poliakov.arbitrage.app.data.dataBase.entities.AlarmConditionEntity
import kotlinx.coroutines.flow.Flow

interface AlarmConditionDao {

    suspend fun insertAlarmCondition(condition: AlarmConditionEntity)

    suspend fun deleteAlarmCondition(id: Int)

    suspend fun updateAlarmEnabled(isEnabled: Boolean, id: Int)

    fun getAllAlarmsFlow(): Flow<List<AlarmConditionEntity>>
}