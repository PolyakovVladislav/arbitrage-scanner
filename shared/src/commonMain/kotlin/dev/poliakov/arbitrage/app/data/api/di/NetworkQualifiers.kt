package dev.poliakov.arbitrage.app.data.api.di

import org.koin.core.qualifier.named

val DefaultClient = named("DefaultClient")
val LBankFundingHistoryClient = named("LBankFundingHistoryClient")


