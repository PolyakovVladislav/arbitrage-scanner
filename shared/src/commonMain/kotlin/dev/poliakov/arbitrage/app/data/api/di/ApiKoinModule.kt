package dev.poliakov.arbitrage.app.data.api.di

import dev.poliakov.arbitrage.app.data.api.AsterApi
import dev.poliakov.arbitrage.app.data.api.BinanceApi
import dev.poliakov.arbitrage.app.data.api.BingxApi
import dev.poliakov.arbitrage.app.data.api.GateApi
import dev.poliakov.arbitrage.app.data.api.LBankApi
import dev.poliakov.arbitrage.app.data.api.MexcApi
import dev.poliakov.arbitrage.app.data.api.OkxApi
import dev.poliakov.arbitrage.app.data.api.impl.AsterApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.BinanceApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.BingxApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.GateApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.LBankApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.MexcApiImpl
import dev.poliakov.arbitrage.app.data.api.impl.OkxApiImpl
import okhttp3.OkHttpClient
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val apiModule = module {
    // OkHttp Clients
    single<OkHttpClient>(DefaultClient) {
        OkHttpClient.Builder()
            .callTimeout(1, TimeUnit.MINUTES)
            .build()
    }

    single<OkHttpClient>(LBankFundingHistoryClient) {
        OkHttpClient.Builder()
            .callTimeout(1, TimeUnit.MINUTES)
            .build()
    }

    // API implementations
    single<MexcApi> { MexcApiImpl(get(DefaultClient)) }
    single<LBankApi> { LBankApiImpl(get(DefaultClient), get(LBankFundingHistoryClient)) }
    single<GateApi> { GateApiImpl(get(DefaultClient)) }
    single<BinanceApi> { BinanceApiImpl(get(DefaultClient)) }
    single<BingxApi> { BingxApiImpl(get(DefaultClient)) }
    single<AsterApi> { AsterApiImpl(get(DefaultClient)) }
    single<OkxApi> { OkxApiImpl(get(DefaultClient)) }
}