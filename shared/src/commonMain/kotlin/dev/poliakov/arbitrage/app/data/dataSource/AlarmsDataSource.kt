package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.alarms.AlarmConditionData
import kotlinx.coroutines.flow.Flow

interface AlarmsDataSource {

    val alarmsFlow: Flow<List<AlarmConditionData>>
    suspend fun insertAlarmCondition(alarmConditionData: AlarmConditionData)
    suspend fun deleteAlarmCondition(id: Int)
    suspend fun updateAlarmEnabled(id: Int, isEnabled: Boolean)
}


