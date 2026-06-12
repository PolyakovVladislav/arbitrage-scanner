package dev.poliakov.arbitrage.app.di

import dev.poliakov.arbitrage.app.data.api.AsterApi
import dev.poliakov.arbitrage.app.data.api.BinanceApi
import dev.poliakov.arbitrage.app.data.api.BingxApi
import dev.poliakov.arbitrage.app.data.api.GateApi
import dev.poliakov.arbitrage.app.data.api.LBankApi
import dev.poliakov.arbitrage.app.data.api.MexcApi
import dev.poliakov.arbitrage.app.data.api.OkxApi
import dev.poliakov.arbitrage.app.data.api.di.DefaultClient
import dev.poliakov.arbitrage.app.data.api.di.LBankFundingHistoryClient
import dev.poliakov.arbitrage.app.data.api.impl.AsterApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.BinanceApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.BingxApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.GateApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.LBankApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.MexcApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.OkxApiImpl
import dev.poliakov.arbitrage.app.data.dataBase.androidDatabaseModule
import dev.poliakov.arbitrage.app.data.dataBase.databaseModule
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
import dev.poliakov.arbitrage.app.data.dataSource.androidUserPreferencesDataStoreModule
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
import dev.poliakov.arbitrage.app.data.dataSource.impl.RemoteConfigDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.SharedCacheDataSourceImpl
import dev.poliakov.arbitrage.app.data.dataSource.impl.UserPreferencesDataSourceImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.AlarmsRepositoryImpl
import dev.poliakov.arbitrage.app.data.repositoryImpl.AsterRepositoryImpl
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
import okhttp3.OkHttpClient
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val androidDataKoinModule = module {
    includes(androidDatabaseModule, databaseModule, androidUserPreferencesDataStoreModule)

    single { DBFlowOptimizationConfig(databaseFlowSampleIntervalMs = 5000L) }
    single {
        RealtimeSpreadFlowOptimizationConfig(
            minRealtimeSpreadPointIntervalMs = 500L,
            maxRealtimeSpreadPoints = 350
        )
    }

    // OkHttp Clients
    single<OkHttpClient>(DefaultClient) {
        OkHttpClient.Builder()
            .callTimeout(1, TimeUnit.MINUTES)
            .build()
    }

    single<OkHttpClient>(LBankFundingHistoryClient) {
        OkHttpClient.Builder()
            .callTimeout(1, TimeUnit.MINUTES)
            .build()
    }

    // API implementations
    single<MexcApi> { MexcApiImpl(get(DefaultClient)) }
    single<LBankApi> { LBankApiImpl(get(DefaultClient), get(LBankFundingHistoryClient)) }
    single<GateApi> { GateApiImpl(get(DefaultClient)) }
    single<BinanceApi> { BinanceApiImpl(get(DefaultClient)) }
    single<BingxApi> { BingxApiImpl(get(DefaultClient)) }
    single<AsterApi> { AsterApiImpl(get(DefaultClient)) }
    single<OkxApi> { OkxApiImpl(get(DefaultClient)) }

    // DataSource implementations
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
    single<RemoteConfigDataSource> { RemoteConfigDataSourceImpl() }
    single<SharedCacheDataSource> { SharedCacheDataSourceImpl() }
    single<CacheDataSource> { CacheDataSourceImpl(get(), get(), get()) }

    // Repository implementations
    single<AlarmsRepository> { AlarmsRepositoryImpl(get(), get()) }
    single<UserPreferencesRepository> { UserPreferencesRepositoryImpl(get()) }
    single<PinnedExchangePairsRepository> { PinnedExchangePairsRepositoryImpl(get()) }
    single<LBankRepository> { LBankRepositoryImpl(get(), get(), get(), get()) }
    single<MexcRepository> { MexcRepositoryImpl(get(), get(), get(), get()) }
    single<GateRepository> { GateRepositoryImpl(get(), get(), get()) }
    single<BinanceRepository> { BinanceRepositoryImpl(get(), get(), get()) }
    single<BingxRepository> { BingxRepositoryImpl(get(), get(), get()) }
    single<AsterRepository> { AsterRepositoryImpl(get(), get(), get()) }
    single<OkxRepository> { OkxRepositoryImpl(get(), get(), get()) }
    single<RemoteConfigRepository> { RemoteConfigRepositoryImpl(get()) }
    single<CacheRepository> { CacheRepositoryImpl(get(), get()) }
}
