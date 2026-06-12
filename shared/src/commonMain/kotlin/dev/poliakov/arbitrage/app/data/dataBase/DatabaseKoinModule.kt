package dev.poliakov.arbitrage.app.data.dataBase

import dev.poliakov.arbitrage.app.data.dataBase.dao.AlarmConditionDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.AlarmTriggeredRecordsDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingCacheDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.FundingsHistoryDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.LimitsCacheDao
import dev.poliakov.arbitrage.app.data.dataBase.dao.PinnedExchangePairsDao
import org.koin.dsl.module

val databaseModule = module {
    single<AppDatabase> {
        createDatabase(get())
    }

    single<AlarmConditionDao> { get<AppDatabase>().alarmConditionDao }
    single<AlarmTriggeredRecordsDao> { get<AppDatabase>().alarmTriggeredRecordsDao }
    single<FundingsHistoryDao> { get<AppDatabase>().fundingsHistoryDao }
    single<PinnedExchangePairsDao> { get<AppDatabase>().pinnedExchangePairDao }
    single<FundingCacheDao> { get<AppDatabase>().fundingCacheDao }
    single<LimitsCacheDao> { get<AppDatabase>().limitsCacheDao }
}
