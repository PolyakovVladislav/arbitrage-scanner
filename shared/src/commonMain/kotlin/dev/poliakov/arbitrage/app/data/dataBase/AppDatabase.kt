package dev.poliakov.arbitrage.app.data.dataBase

import app.cash.sqldelight.db.SqlDriver
import dev.poliakov.arbitrage.app.data.dataBase.dao.impl.AlarmConditionDaoImpl
import dev.poliakov.arbitrage.app.data.dataBase.dao.impl.AlarmTriggeredRecordsDaoImpl
import dev.poliakov.arbitrage.app.data.dataBase.dao.impl.FundingCacheDaoImpl
import dev.poliakov.arbitrage.app.data.dataBase.dao.impl.FundingsHistoryDaoImpl
import dev.poliakov.arbitrage.app.data.dataBase.dao.impl.LimitsCacheDaoImpl
import dev.poliakov.arbitrage.app.data.dataBase.dao.impl.PinnedExchangePairsDaoImpl

class AppDatabase(
    internal val database: Database
) {
    val alarmConditionsQueries get() = database.alarm_conditionsQueries
    val alarmTriggeredRecordsQueries get() = database.alarm_triggered_recordsQueries
    val fundingCacheQueries get() = database.funding_cacheQueries
    val fundingsHistoryQueries get() = database.fundings_historyQueries
    val limitsCacheQueries get() = database.limits_cacheQueries
    val pinnedExchangePairQueries get() = database.pinned_exchange_pairQueries

    val alarmConditionDao = AlarmConditionDaoImpl(this)
    val alarmTriggeredRecordsDao = AlarmTriggeredRecordsDaoImpl(this)
    val fundingsHistoryDao = FundingsHistoryDaoImpl(this)
    val pinnedExchangePairDao = PinnedExchangePairsDaoImpl(this)
    val fundingCacheDao = FundingCacheDaoImpl(this)
    val limitsCacheDao = LimitsCacheDaoImpl(this)
}

fun createDatabase(driver: SqlDriver): AppDatabase {
    val sqldelightDatabase = Database(driver)
    return AppDatabase(sqldelightDatabase)
}
