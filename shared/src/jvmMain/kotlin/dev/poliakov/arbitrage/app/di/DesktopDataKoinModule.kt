package dev.poliakov.arbitrage.app.di

import dev.poliakov.arbitrage.app.data.dataBase.databaseModule
import dev.poliakov.arbitrage.app.data.dataBase.desktopDatabaseModule
import dev.poliakov.arbitrage.app.data.dataSource.AlarmsDataSource
import dev.poliakov.arbitrage.app.data.dataSource.AlarmsTriggeredDataSource
import dev.poliakov.arbitrage.app.data.dataSource.AsterDataSource
import dev.poliakov.arbitrage.app.data.dataSource.BinanceDataSource
import dev.poliakov.arbitrage.app.data.dataSource.BingxDataSource
import dev.poliakov.arbitrage.app.data.dataSource.CacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.GateDataSource
import dev.poliakov.arbitrage.app.data.dataSource.LBankDataSource
import dev.poliakov.arbitrage.app.data.dataSource.MexcDataSource
import dev.poliakov.arbitrage.app.data.dataSource.OkxDataSource
import dev.poliakov.arbitrage.app.data.dataSource.PinnedExchangePairsDataSource
import dev.poliakov.arbitrage.app.data.dataSource.RemoteConfigDataSource
import dev.poliakov.arbitrage.app.data.dataSource.SharedCacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.UserPreferencesDataSource
import dev.poliakov.arbitrage.app.data.dataSource.desktopUserPreferencesDataStoreModule
import dev.poliakov.arbitrage.app.data.dataSource.impl.AlarmsDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.AlarmsTriggeredDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.AsterDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.BinanceDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.BingxDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.CacheDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.GateDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.LBankDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.MexcDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.OkxDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.PinnedExchangePairsDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.RemoteConfigDataSourceJvmStub
import dev.poliakov.arbitrage.app.data.dataSource.impl.SharedCacheDataSourceJvmStub
import dev.poliakov.arbitrage.app.data.dataSource.impl.UserPreferencesDataSourceImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.AlarmsRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.AsterRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.BackgroundWorkFetchSchedulerDesktopImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.BinanceRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.BingxRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.CacheRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.GateRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.LBankRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.MexcRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.OkxRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.PinnedExchangePairsRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.RemoteConfigRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.UserPreferencesRepositoryImpl
import dev.poliakov.arbitrage.app.domain.AlarmsRepository
import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.CacheRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.PinnedExchangePairsRepository
import dev.poliakov.arbitrage.app.domain.RemoteConfigRepository
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

val desktopDataKoinModule = module {
    includes(desktopDatabaseModule, databaseModule, desktopUserPreferencesDataStoreModule)

    single { DBFlowOptimizationConfig(databaseFlowSampleIntervalMs = 0L) }
    single {
        RealtimeSpreadFlowOptimizationConfig(
            minRealtimeSpreadPointIntervalMs = 100L,
            maxRealtimeSpreadPoints = 2000
        )
    }
    single<RemoteConfigDataSource> { RemoteConfigDataSourceJvmStub() }
    single<SharedCacheDataSource> { SharedCacheDataSourceJvmStub() }

    single<BackgroundWorkFetchScheduler> {
        BackgroundWorkFetchSchedulerDesktopImpl(
            scope = get(),
            fetchFundingsHistoryUseCase = get(),
            fetchAllExchangesUseCase = get(),
            fetchAllPricesUseCase = get(),
            cleanOldFundingHistoryDataUseCase = get(),
            cleanOldFundingsDataUseCase = get(),
            cleanOldLimitsDataUseCase = get()
        )
    }

    // DataSource implementations (APIs provided by shared apiModule)
    single<MexcDataSource> { MexcDataSourceImpl(get(), get(), get()) }
    single<LBankDataSource> { LBankDataSourceImpl(get(), get(), get(), get()) }
    single<GateDataSource> { GateDataSourceImpl(get(), get(), get()) }
    single<BingxDataSource> { BingxDataSourceImpl(get(), get(), get(), get(), get()) }
    single<AsterDataSource> { AsterDataSourceImpl(get(), get()) }
    single<UserPreferencesDataSource> { UserPreferencesDataSourceImpl(get(), get()) }
    single<AlarmsDataSource> { AlarmsDataSourceImpl(get()) }
    single<AlarmsTriggeredDataSource> { AlarmsTriggeredDataSourceImpl(get()) }
    single<PinnedExchangePairsDataSource> { PinnedExchangePairsDataSourceImpl(get()) }
    single<BinanceDataSource> { BinanceDataSourceImpl(get(), get()) }
    single<OkxDataSource> { OkxDataSourceImpl(get(), get()) }
    single<CacheDataSource> { CacheDataSourceImpl(get(), get(), get()) }

    // Repository implementations
    single<AlarmsRepository> { AlarmsRepositoryImpl(get(), get()) }
    single<UserPreferencesRepository> { UserPreferencesRepositoryImpl(get()) }
    single<PinnedExchangePairsRepository> { PinnedExchangePairsRepositoryImpl(get()) }
    single<LBankRepository> { LBankRepositoryImpl(get(), get(), get(), get<CoroutineScope>()) }
    single<MexcRepository> { MexcRepositoryImpl(get(), get(), get(), get<CoroutineScope>()) }
    single<GateRepository> { GateRepositoryImpl(get(), get(), get<CoroutineScope>()) }
    single<BinanceRepository> { BinanceRepositoryImpl(get(), get(), get<CoroutineScope>()) }
    single<BingxRepository> { BingxRepositoryImpl(get(), get(), get<CoroutineScope>()) }
    single<AsterRepository> { AsterRepositoryImpl(get(), get(), get<CoroutineScope>()) }
    single<OkxRepository> { OkxRepositoryImpl(get(), get(), get<CoroutineScope>()) }
    single<RemoteConfigRepository> { RemoteConfigRepositoryImpl(get()) }
    single<CacheRepository> { CacheRepositoryImpl(get(), get()) }
}
