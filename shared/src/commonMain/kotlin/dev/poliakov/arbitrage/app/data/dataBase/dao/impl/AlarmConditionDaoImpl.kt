package dev.poliakov.arbitrage.app.data.dataBase.dao.impl

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.poliakov.arbitrage.app.data.dataBase.AppDatabase
import dev.poliakov.arbitrage.app.data.dataBase.dao.AlarmConditionDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.AlarmConditionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AlarmConditionDaoImpl(
    private val database: AppDatabase
) : AlarmConditionDao {

    override suspend fun insertAlarmCondition(condition: AlarmConditionEntity) {
        database.alarmConditionsQueries.insertAlarmCondition(
            id = if (condition.id == 0) null else condition.id.toLong(),
            isEnabled = if (condition.isEnabled) 1L else 0L,
            tokenList = condition.tokenList,
            exchangeList = condition.exchangeList,
            fundingSpreadConditionValue = condition.fundingSpreadConditionValue,
            fundingSpreadMathCondition = condition.fundingSpreadMathCondition,
            fundingSpreadConditionEnabled = if (condition.fundingSpreadConditionEnabled) 1L else 0L,
            fundingAndSpreadCondition = condition.fundingAndSpreadCondition,
            spreadConditionValue = condition.spreadConditionValue,
            spreadMathCondition = condition.spreadMathCondition,
            spreadConditionEnabled = if (condition.spreadConditionEnabled) 1L else 0L
        )
    }

    override suspend fun deleteAlarmCondition(id: Int) {
        database.alarmConditionsQueries.deleteAlarmCondition(id.toLong())
    }

    override suspend fun updateAlarmEnabled(isEnabled: Boolean, id: Int) {
        database.alarmConditionsQueries.updateAlarmEnabled(
            isEnabled = if (isEnabled) 1L else 0L,
            id = id.toLong()
        )
    }

    override fun getAllAlarmsFlow(): Flow<List<AlarmConditionEntity>> {
        return database.alarmConditionsQueries
            .getAllAlarms()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    AlarmConditionEntity(
                        id = row.id.toInt(),
                        isEnabled = row.isEnabled != 0L,
                        tokenList = row.tokenList,
                        exchangeList = row.exchangeList,
                        fundingSpreadConditionValue = row.fundingSpreadConditionValue,
                        fundingSpreadMathCondition = row.fundingSpreadMathCondition,
                        fundingSpreadConditionEnabled = row.fundingSpreadConditionEnabled != 0L,
                        fundingAndSpreadCondition = row.fundingAndSpreadCondition,
                        spreadConditionValue = row.spreadConditionValue,
                        spreadMathCondition = row.spreadMathCondition,
                        spreadConditionEnabled = row.spreadConditionEnabled != 0L
                    )
                }
            }
    }
}




