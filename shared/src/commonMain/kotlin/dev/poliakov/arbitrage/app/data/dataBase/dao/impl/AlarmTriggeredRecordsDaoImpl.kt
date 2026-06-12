package dev.poliakov.arbitrage.app.data.dataBase.dao.impl

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.poliakov.arbitrage.app.data.dataBase.AppDatabase
import dev.poliakov.arbitrage.app.data.dataBase.dao.AlarmTriggeredRecordsDao
import dev.poliakov.arbitrage.app.data.dataBase.entities.AlarmTriggeredRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AlarmTriggeredRecordsDaoImpl(
    private val database: AppDatabase
) : AlarmTriggeredRecordsDao {

    override suspend fun insert(record: AlarmTriggeredRecordEntity) {
        database.alarmTriggeredRecordsQueries.insertAlarmTriggeredRecord(
            id = if (record.id == 0) null else record.id.toLong(),
            alarmConditionId = record.alarmConditionId.toLong(),
            token = record.token,
            exchangeOne = record.exchangeOne,
            exchangeOnePositionType = record.exchangeOnePositionType,
            exchangeTwo = record.exchangeTwo,
            exchangeTwoPositionType = record.exchangeTwoPositionType,
            timestamp = record.timestamp.toLong(),
            fundingSpread = record.fundingSpread?.toDouble(),
            spread = record.spread.toDouble()
        )
    }

    override fun getAllRecordsFlow(): Flow<List<AlarmTriggeredRecordEntity>> {
        return database.alarmTriggeredRecordsQueries
            .getAllRecords()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    AlarmTriggeredRecordEntity(
                        id = row.id.toInt(),
                        alarmConditionId = row.alarmConditionId.toInt(),
                        token = row.token,
                        exchangeOne = row.exchangeOne,
                        exchangeOnePositionType = row.exchangeOnePositionType,
                        exchangeTwo = row.exchangeTwo,
                        exchangeTwoPositionType = row.exchangeTwoPositionType,
                        timestamp = row.timestamp.toLong(),
                        fundingSpread = row.fundingSpread?.toFloat(),
                        spread = row.spread.toFloat()
                    )
                }
            }
    }

    override suspend fun deleteById(id: Int) {
        database.alarmTriggeredRecordsQueries.deleteById(id.toLong())
    }
}




