package dev.poliakov.arbitrage.app.di

import dev.poliakov.arbitrage.MainViewModel
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.AlarmDialogViewModel
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.AlarmsViewModel
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.ArbitrageViewModel
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.ExchangePairViewModel
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.FilterViewModel
import dev.poliakov.arbitrage.app.ui.screens.settingsScreen.SettingsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel {
        MainViewModel(
            userPreferencesRepository = get(),
            backgroundWorkFetchScheduler = get(),
            fetchFundingsHistoryUseCase = get()
        )
    }

    viewModel {
        AlarmDialogViewModel(
            alarmsRepository = get(),
            getExchangePairListUseCase = get()
        )
    }

    viewModel {
        AlarmsViewModel(
            userPreferencesRepository = get(),
            alarmsRepository = get()
        )
    }

    viewModel {
        ArbitrageViewModel(
            getFilteredExchangePairListFlowUseCase = get(),
            fetchRepetitiveExchangeUseCase = get(),
            isDemoEnabledUseCase = get(),
            pinnedExchangePairsRepository = get(),
            alarmsRepository = get(),
            backgroundWorkFetchScheduler = get()
        )
    }

    viewModel {
        ExchangePairViewModel(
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

    viewModel {
        FilterViewModel(
            userPreferencesRepository = get(),
            scope = get()
        )
    }

    viewModel {
        SettingsViewModel(
            bingxApiCredentialsFlowUseCase = get(),
            updateBingxApiCredentialsUseCase = get()
        )
    }
}

