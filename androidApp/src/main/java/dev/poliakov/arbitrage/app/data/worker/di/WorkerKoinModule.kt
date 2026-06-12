package dev.poliakov.arbitrage.app.data.worker.di

import dev.poliakov.arbitrage.app.data.repositoryImpl.BackgroundWorkFetchSchedulerImpl
import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val workerModule = module {
    single<BackgroundWorkFetchScheduler> {
        BackgroundWorkFetchSchedulerImpl(androidContext())
    }
}

