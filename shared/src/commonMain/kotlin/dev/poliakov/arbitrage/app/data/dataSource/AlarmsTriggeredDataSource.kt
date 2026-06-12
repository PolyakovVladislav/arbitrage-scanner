package dev.poliakov.arbitrage.app.data.dataSource

import dev.poliakov.arbitrage.app.data.dataSource.models.alarms.AlarmTriggeredRecordsData
import kotlinx.coroutines.flow.Flow

interface AlarmsTriggeredDataSource {

    val alarmsTriggeredRecordsFlow: Flow<List<AlarmTriggeredRecordsData>>
    suspend fun addAlarmTriggeredRecord(
        alarmConditionId: Int,
        token: String,
        exchangeOne: String,
        exchangeOnePositionType: String,
        exchangeTwo: String,
        exchangeTwoPositionType: String,
        timestamp: Long,
        fundingSpread: Float?,
        spread: Float
    )

    suspend fun deleteAlarmTriggeredRecords(id: Int)
    suspend fun deleteOldRecords(allowedAge: Long)
}


