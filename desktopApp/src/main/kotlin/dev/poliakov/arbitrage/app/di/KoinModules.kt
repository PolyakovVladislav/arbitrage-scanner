package dev.poliakov.arbitrage.app.di

import dev.poliakov.arbitrage.di.desktopUseCaseModule
import org.koin.core.module.Module

val desktopKoinModules: List<Module> = listOf(
    appModule,
    desktopDataKoinModule,
    sharedKoinModule,
    desktopUseCaseModule,
    viewModelModule
)
