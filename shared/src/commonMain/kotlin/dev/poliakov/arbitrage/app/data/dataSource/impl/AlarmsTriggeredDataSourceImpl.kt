package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.dataBase.dao.AlarmTriggeredRecordsDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.AlarmTriggeredRecordEntity
import dev.poliakov.arbitrage.app.data.dataSource.AlarmsTriggeredDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.alarms.AlarmTriggeredRecordsData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AlarmsTriggeredDataSourceImpl(
    private val alarmTriggeredRecordsDao: AlarmTriggeredRecordsDao
) : AlarmsTriggeredDataSource {

    override val alarmsTriggeredRecordsFlow: Flow<List<AlarmTriggeredRecordsData>> =
        alarmTriggeredRecordsDao.getAllRecordsFlow()
            .flowOn(Dispatchers.IO)
            .map { entities ->
                entities.map { it.toData() }
            }

    override suspend fun addAlarmTriggeredRecord(
        alarmConditionId: Int,
        token: String,
        exchangeOne: String,
        exchangeOnePositionType: String,
        exchangeTwo: String,
        exchangeTwoPositionType: String,
        timestamp: Long,
        fundingSpread: Float?,
        spread: Float
    ) = withContext(Dispatchers.IO) {
        alarmTriggeredRecordsDao.insert(
            AlarmTriggeredRecordEntity(
                alarmConditionId = alarmConditionId,
                token = token,
                exchangeOne = exchangeOne,
                exchangeOnePositionType = exchangeOnePositionType,
                exchangeTwo = exchangeTwo,
                exchangeTwoPositionType = exchangeTwoPositionType,
                timestamp = timestamp,
                fundingSpread = fundingSpread,
                spread = spread
            )
        )
    }

    override suspend fun deleteAlarmTriggeredRecords(id: Int) {
        withContext(Dispatchers.IO) {
            alarmTriggeredRecordsDao.deleteById(id)
        }
    }

    override suspend fun deleteOldRecords(allowedAge: Long) {
        withContext(Dispatchers.Default) {
            alarmsTriggeredRecordsFlow
                .first()
                .filter { entity ->
                    entity.timestamp < System.currentTimeMillis() - allowedAge
                }.forEach { oldEntity ->
                    deleteAlarmTriggeredRecords(oldEntity.id)
                }
        }
    }

    private fun AlarmTriggeredRecordEntity.toData(): AlarmTriggeredRecordsData =
        AlarmTriggeredRecordsData(
            id = id,
            alarmConditionId = alarmConditionId,
            token = token,
            exchangeOne = exchangeOne,
            exchangeOnePositionType = exchangeOnePositionType,
            exchangeTwo = exchangeTwo,
            exchangeTwoPositionType = exchangeTwoPositionType,
            timestamp = timestamp,
            fundingSpread = fundingSpread,
            spread = spread
        )
}