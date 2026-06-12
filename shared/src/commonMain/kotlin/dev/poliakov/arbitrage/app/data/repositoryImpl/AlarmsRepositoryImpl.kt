package dev.poliakov.arbitrage.app.data.repositoryImpl

import dev.poliakov.arbitrage.app.data.dataSource.AlarmsDataSource
import dev.poliakov.arbitrage.app.data.dataSource.AlarmsTriggeredDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.alarms.AlarmConditionData
import dev.poliakov.arbitrage.app.data.dataSource.models.alarms.AlarmTriggeredRecordsData
import dev.poliakov.arbitrage.app.domain.AlarmsRepository
import dev.poliakov.arbitrage.app.domain.models.alarms.AlarmCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.AlarmTriggeredRecord
import dev.poliakov.arbitrage.app.domain.models.alarms.LogicalCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.MathCondition
import dev.poliakov.arbitrage.app.domain.models.alarms.TokenAlarmCondition
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.utils.fromJson
import dev.poliakov.arbitrage.utils.toJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AlarmsRepositoryImpl(
    private val alarmsDataSource: AlarmsDataSource,
    private val alarmTriggeredRecordsDataSource: AlarmsTriggeredDataSource
) : AlarmsRepository {

    override val alarmsFlow: Flow<List<AlarmCondition>> = alarmsDataSource
        .alarmsFlow
        .flowOn(Dispatchers.Default)
        .map { entities -> entities.map { it.toDomain() } }

    override val alarmTriggeredRecordsFlow: Flow<List<AlarmTriggeredRecord>> =
        alarmTriggeredRecordsDataSource
            .alarmsTriggeredRecordsFlow
            .flowOn(Dispatchers.Default)
            .map { list -> list.map { it.toDomain() } }

    override suspend fun addAlarm(alarmCondition: AlarmCondition) {
        withContext(Dispatchers.Default) {
            alarmsDataSource.insertAlarmCondition(alarmCondition.toData())
        }
    }

    override suspend fun removeAlarm(id: Int) {
        alarmsDataSource.deleteAlarmCondition(id)
        alarmTriggeredRecordsFlow
            .first()
            .filter { alarmsTriggeredRecord -> alarmsTriggeredRecord.alarmId == id }
            .forEach { alarmsTriggeredRecord ->
                alarmTriggeredRecordsDataSource.deleteAlarmTriggeredRecords(alarmsTriggeredRecord.id)
            }
    }

    override suspend fun updateAlarmEnabled(id: Int, isEnabled: Boolean) {
        alarmsDataSource.updateAlarmEnabled(id, isEnabled)
    }

    override suspend fun getAvailableId(): Int {
        return withContext(Dispatchers.Default) {
            val currentAlarms = alarmsDataSource.alarmsFlow.first()
            return@withContext (currentAlarms.maxOfOrNull { it.id } ?: 0) + 1
        }
    }

    override suspend fun addAlarmTriggeredRecord(
        alarmConditionId: Int,
        token: String,
        exchangeOne: ExchangeName,
        exchangeOnePositionType: PositionType,
        exchangeTwo: ExchangeName,
        exchangeTwoPositionType: PositionType,
        timestamp: Long,
        fundingSpread: Float?,
        spread: Float
    ) = withContext(Dispatchers.Default) {
        alarmTriggeredRecordsDataSource.deleteOldRecords(1 * 60 * 60 * 1000L)
        alarmTriggeredRecordsDataSource.addAlarmTriggeredRecord(
            alarmConditionId = alarmConditionId,
            token = token,
            exchangeOne = exchangeOne.name,
            exchangeOnePositionType = exchangeOnePositionType.name,
            exchangeTwo = exchangeTwo.name,
            exchangeTwoPositionType = exchangeTwoPositionType.name,
            timestamp = timestamp,
            fundingSpread = fundingSpread,
            spread = spread
        )
    }

    private fun AlarmConditionData.toDomain(): AlarmCondition {
        return AlarmCondition(
            id = id,
            isEnabled = isEnabled,
            tokens = tokenList.fromJson<TokenAlarmCondition>(),
            exchanges = exchangeList.fromJson<List<ExchangeName>>(),
            fundingSpreadConditionValue = fundingSpreadConditionValue,
            fundingSpreadMathCondition = MathCondition.valueOf(fundingSpreadMathCondition),
            fundingSpreadConditionEnabled = fundingSpreadConditionEnabled,
            fundingAndSpreadCondition = LogicalCondition.valueOf(fundingAndSpreadCondition),
            spreadConditionValue = spreadConditionValue,
            spreadMathCondition = MathCondition.valueOf(spreadMathCondition),
            spreadConditionEnabled = spreadConditionEnabled
        )
    }

    private fun AlarmCondition.toData(): AlarmConditionData {
        return AlarmConditionData(
            id = id,
            isEnabled = isEnabled,
            tokenList = tokens.toJson(),
            exchangeList = exchanges.toJson(),
            fundingSpreadConditionValue = fundingSpreadConditionValue,
            fundingSpreadMathCondition = fundingSpreadMathCondition.name,
            fundingSpreadConditionEnabled = fundingSpreadConditionEnabled,
            fundingAndSpreadCondition = fundingAndSpreadCondition.name,
            spreadConditionValue = spreadConditionValue,
            spreadMathCondition = spreadMathCondition.name,
            spreadConditionEnabled = spreadConditionEnabled
        )
    }

    private fun AlarmTriggeredRecordsData.toDomain(): AlarmTriggeredRecord =
        AlarmTriggeredRecord(
            id = id,
            alarmId = alarmConditionId,
            token = token,
            exchangeOne = ExchangeName.valueOf(exchangeOne),
            exchangeOnePositionType = PositionType.valueOf(exchangeOnePositionType),
            exchangeTwo = ExchangeName.valueOf(exchangeTwo),
            exchangeTwoPositionType = PositionType.valueOf(exchangeTwoPositionType),
            timestamp = timestamp,
            fundingSpread = fundingSpread,
            spread = spread
        )
}