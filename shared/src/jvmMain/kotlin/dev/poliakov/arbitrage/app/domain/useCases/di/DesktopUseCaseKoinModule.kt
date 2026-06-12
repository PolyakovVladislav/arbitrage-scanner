package dev.poliakov.arbitrage.app.domain.useCases.di

import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.IsDemoEnabledUseCase
import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.IsDemoEnabledUseCaseDesktop
import org.koin.dsl.module

val desktopUseCaseModule = module {
    single<IsDemoEnabledUseCase> { IsDemoEnabledUseCaseDesktop() }
}
