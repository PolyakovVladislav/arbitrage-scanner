package dev.poliakov.arbitrage.app.domain.useCases.di

import dev.poliakov.arbitrage.app.domain.useCases.BingxApiCredentialsFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.FetchAllExchangesUseCase
import dev.poliakov.arbitrage.app.domain.useCases.FetchAllPricesUseCase
import dev.poliakov.arbitrage.app.domain.useCases.FetchRepetitiveExchangeUseCase
import dev.poliakov.arbitrage.app.domain.useCases.FetchRepetitiveTokenUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetExchangePairListUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetFilteredExchangePairListFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetHistorySpreadsUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetRealtimeSpreadsFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetSingleExchangePairFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.TestUseCase
import dev.poliakov.arbitrage.app.domain.useCases.UpdateBingxApiCredentialsUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldFundingHistoryDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldFundingsDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.cleanup.CleanOldLimitsDataUseCase
import dev.poliakov.arbitrage.app.domain.useCases.fundingHistory.FetchFundingHistoryUseCase
import dev.poliakov.arbitrage.app.domain.useCases.fundingHistory.FetchFundingsHistoryUseCase
import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.InitializeRemoteConfigUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val useCaseModule = module {
    singleOf(::TestUseCase)
    singleOf(::FetchAllExchangesUseCase)
    singleOf(::FetchAllPricesUseCase)
    singleOf(::FetchRepetitiveExchangeUseCase)
    singleOf(::FetchRepetitiveTokenUseCase)
    singleOf(::GetExchangePairListUseCase)
    singleOf(::GetFilteredExchangePairListFlowUseCase)
    singleOf(::GetHistorySpreadsUseCase)
    singleOf(::GetRealtimeSpreadsFlowUseCase)
    singleOf(::GetSingleExchangePairFlowUseCase)
    singleOf(::CleanOldFundingHistoryDataUseCase)
    singleOf(::CleanOldFundingsDataUseCase)
    singleOf(::CleanOldLimitsDataUseCase)
    singleOf(::FetchFundingHistoryUseCase)
    singleOf(::FetchFundingsHistoryUseCase)
    singleOf(::InitializeRemoteConfigUseCase)
    singleOf(::BingxApiCredentialsFlowUseCase)
    singleOf(::UpdateBingxApiCredentialsUseCase)
}

