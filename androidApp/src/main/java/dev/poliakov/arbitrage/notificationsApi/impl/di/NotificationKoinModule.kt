package dev.poliakov.arbitrage.notificationsApi.impl.di

import dev.poliakov.arbitrage.notificationsApi.api.AppNotification
import dev.poliakov.arbitrage.notificationsApi.impl.impl.AppNotificationImpl
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val notificationModule = module {
    single<AppNotification> { AppNotificationImpl(androidContext()) }
}

