package dev.poliakov.arbitrage.app.data.repositoryImpl.di

import dev.poliakov.arbitrage.app.data.repositoryImpl.BackgroundWorkFetchSchedulerImpl
import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import org.koin.dsl.module

val repositoryModule = module {
    single<BackgroundWorkFetchScheduler> { BackgroundWorkFetchSchedulerImpl(get()) }
}

