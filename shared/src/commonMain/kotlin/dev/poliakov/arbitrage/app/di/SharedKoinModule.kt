package dev.poliakov.arbitrage.app.di

import dev.poliakov.arbitrage.app.data.api.di.apiModule
import dev.poliakov.arbitrage.app.data.dataBase.databaseModule
import dev.poliakov.arbitrage.app.data.security.UserPreferencesCryptoService
import dev.poliakov.arbitrage.app.domain.useCases.di.useCaseModule
import org.koin.dsl.module

val sharedKoinModule = module {
    includes(
        databaseModule,
        apiModule,
        useCaseModule
    )

    single { UserPreferencesCryptoService() }
}
