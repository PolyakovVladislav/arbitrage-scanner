package dev.poliakov.arbitrage.app.data.dataSource.impl

import dev.poliakov.arbitrage.app.data.dataBase.dao.AlarmConditionDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.AlarmConditionEntity
import dev.poliakov.arbitrage.app.data.dataSource.AlarmsDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.alarms.AlarmConditionData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AlarmsDataSourceImpl(
    private val alarmConditionDao: AlarmConditionDao
) : AlarmsDataSource {

    override val alarmsFlow: Flow<List<AlarmConditionData>>
        get() = alarmConditionDao
            .getAllAlarmsFlow()
            .map { list -> list.map { it.toData() } }
            .flowOn(Dispatchers.IO)

    override suspend fun insertAlarmCondition(alarmConditionData: AlarmConditionData) {
        withContext(Dispatchers.IO) {
            alarmConditionDao.insertAlarmCondition(alarmConditionData.toEntity())
        }
    }

    override suspend fun deleteAlarmCondition(id: Int) {
        withContext(Dispatchers.IO) {
            alarmConditionDao.deleteAlarmCondition(id)
        }
    }

    override suspend fun updateAlarmEnabled(id: Int, isEnabled: Boolean) {
        withContext(Dispatchers.IO) {
            alarmConditionDao.updateAlarmEnabled(isEnabled, id)
        }
    }

    private fun AlarmConditionEntity.toData(): AlarmConditionData {
        return AlarmConditionData(
            id = id,
            isEnabled = isEnabled,
            tokenList = tokenList,
            exchangeList = exchangeList,
            fundingSpreadConditionValue = fundingSpreadConditionValue,
            fundingSpreadMathCondition = fundingSpreadMathCondition,
            fundingSpreadConditionEnabled = fundingSpreadConditionEnabled,
            fundingAndSpreadCondition = fundingAndSpreadCondition,
            spreadConditionValue = spreadConditionValue,
            spreadMathCondition = spreadMathCondition,
            spreadConditionEnabled = spreadConditionEnabled
        )
    }

    private fun AlarmConditionData.toEntity(): AlarmConditionEntity {
        return AlarmConditionEntity(
            id = id,
            isEnabled = isEnabled,
            tokenList = tokenList,
            exchangeList = exchangeList,
            fundingSpreadConditionValue = fundingSpreadConditionValue,
            fundingSpreadMathCondition = fundingSpreadMathCondition,
            fundingSpreadConditionEnabled = fundingSpreadConditionEnabled,
            fundingAndSpreadCondition = fundingAndSpreadCondition,
            spreadConditionValue = spreadConditionValue,
            spreadMathCondition = spreadMathCondition,
            spreadConditionEnabled = spreadConditionEnabled
        )
    }
}