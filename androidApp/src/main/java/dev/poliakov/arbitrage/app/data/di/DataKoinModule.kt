package dev.poliakov.arbitrage.app.data.di

import android.content.Context
import android.content.IntentFilter
import android.os.Build
import androidx.core.content.ContextCompat
import dev.poliakov.arbitrage.scheduler.SchedulerApi
import dev.poliakov.arbitrage.scheduler.SchedulerApiImpl
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dataModule = module {
    single<SchedulerApi> {
        val scheduler = SchedulerApiImpl()
        val context = androidContext()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(
                scheduler,
                IntentFilter(SchedulerApiImpl.ACTION),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            ContextCompat.registerReceiver(
                context,
                scheduler,
                IntentFilter(SchedulerApiImpl.ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        scheduler
    }
}


