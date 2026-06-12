package dev.poliakov.arbitrage.di

import org.koin.core.context.GlobalContext

inline fun <reified T> koinInject(): T {
    return GlobalContext.get().get()
}
