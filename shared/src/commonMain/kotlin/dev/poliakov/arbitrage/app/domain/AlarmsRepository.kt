package dev.poliakov.arbitrage.app.domain

import dev.poliakov.arbitrage.app.domain.models.alarms.AlarmCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.AlarmTriggeredRecord
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import kotlinx.coroutines.flow.Flow

interface AlarmsRepository {

    val alarmsFlow: Flow<List<AlarmCondition>>
    val alarmTriggeredRecordsFlow: Flow<List<AlarmTriggeredRecord>>
    suspend fun addAlarm(alarmCondition: AlarmCondition)
    suspend fun removeAlarm(id: Int)
    suspend fun updateAlarmEnabled(id: Int, isEnabled: Boolean)
    suspend fun getAvailableId(): Int
    suspend fun addAlarmTriggeredRecord(
        alarmConditionId: Int,
        token: String,
        exchangeOne: ExchangeName,
        exchangeOnePositionType: PositionType,
        exchangeTwo: ExchangeName,
        exchangeTwoPositionType: PositionType,
        timestamp: Long,
        fundingSpread: Float?,
        spread: Float
    )
}