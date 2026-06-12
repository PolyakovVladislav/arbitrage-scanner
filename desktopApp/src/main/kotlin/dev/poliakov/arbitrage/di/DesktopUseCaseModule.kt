package dev.poliakov.arbitrage.di

import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.IsDemoEnabledUseCase
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import org.koin.dsl.module

// Desktop: IsDemoEnabledUseCase stub - always returns true (no Firebase/RemoteConfig)
val desktopUseCaseModule = module {
    single<IsDemoEnabledUseCase> {
        object : IsDemoEnabledUseCase {
            override fun invoke() = DataResult.Success(true, getCurrentTimestamp())
        }
    }
}
