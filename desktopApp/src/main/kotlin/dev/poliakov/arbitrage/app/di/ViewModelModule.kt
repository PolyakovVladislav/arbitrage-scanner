package dev.poliakov.arbitrage.app.di

import dev.poliakov.arbitrage.MainViewModel
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.AlarmDialogViewModel
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.AlarmsViewModel
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.ArbitrageViewModel
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.ExchangePairViewModel
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.FilterViewModel
import dev.poliakov.arbitrage.app.ui.screens.settingsScreen.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

val viewModelModule = module {
    single {
        MainViewModel(
            fetchFundingsHistoryUseCase = get(),
            fetchRepetitiveExchangeUseCase = get(),
            scope = get<CoroutineScope>()
        )
    }

    single {
        AlarmDialogViewModel(
            scope = get(),
            alarmsRepository = get(),
            getExchangePairListUseCase = get()
        )
    }

    single {
        AlarmsViewModel(
            scope = get(),
            userPreferencesRepository = get(),
            alarmsRepository = get()
        )
    }

    single {
        ArbitrageViewModel(
            scope = get(),
            getFilteredExchangePairListFlowUseCase = get(),
            isDemoEnabledUseCase = get(),
            pinnedExchangePairsRepository = get(),
            alarmsRepository = get()
        )
    }

    single {
        ExchangePairViewModel(
            scope = get(),
            getSingleExchangePairFlowUseCase = get(),
            getRealtimeSpreadsFlowUseCase = get(),
            geyGetHistorySpreadsUseCase = get(),
            cacheRepository = get(),
            fetchRepetitiveTokenUseCase = get(),
            isDemoEnabledUseCase = get(),
            fetchFundingHistoryUseCase = get(),
            pinnedExchangePairsRepository = get()
        )
    }

    single {
        FilterViewModel(
            userPreferencesRepository = get(),
            scope = get()
        )
    }

    single {
        SettingsViewModel(
            bingxApiCredentialsFlowUseCase = get(),
            updateBingxApiCredentialsUseCase = get(),
            scope = get()
        )
    }
}
