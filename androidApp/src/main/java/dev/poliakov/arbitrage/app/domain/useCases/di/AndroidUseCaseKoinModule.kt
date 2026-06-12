package dev.poliakov.arbitrage.app.domain.useCases.di

import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.IsDemoEnabledUseCase
import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.IsDemoEnabledUseCaseImpl
import org.koin.dsl.module

/**
 * Android-specific use case Koin module.
 * Contains use cases that depend on Android-specific APIs (e.g., BuildConfig).
 */
val androidUseCaseModule = module {
    single<IsDemoEnabledUseCase> { IsDemoEnabledUseCaseImpl(get()) }
}


