package dev.poliakov.arbitrage.utils

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

fun <T1, T2, R> combineLatestAny(
    f1: Flow<T1>,
    f2: Flow<T2>,
    transform: (T1, T2) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null

    suspend fun emitIfReady() {
        val a = v1
        val b = v2
        if (a != null && b != null) send(transform(a, b)) else send(null)
    }

    launch { f1.collect { v1 = it; emitIfReady() } }
    launch { f2.collect { v2 = it; emitIfReady() } }
}.filterNotNull()

fun <T1, T2, T3, R> combineLatestAny(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    transform: (T1, T2, T3) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null

    suspend fun emitIfReady() {
        val a = v1
        val b = v2
        val c = v3
        if (a != null && b != null && c != null) send(transform(a, b, c)) else send(null)
    }

    launch { f1.collect { v1 = it; emitIfReady() } }
    launch { f2.collect { v2 = it; emitIfReady() } }
    launch { f3.collect { v3 = it; emitIfReady() } }
}.filterNotNull()

fun <T1, T2, T3, T4, R> combineLatestAny(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    transform: (T1, T2, T3, T4) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null

    suspend fun emitIfReady() {
        val a = v1
        val b = v2
        val c = v3
        val d = v4
        if (a != null && b != null && c != null && d != null) send(transform(a, b, c, d)) else send(
            null
        )
    }

    launch { f1.collect { v1 = it; emitIfReady() } }
    launch { f2.collect { v2 = it; emitIfReady() } }
    launch { f3.collect { v3 = it; emitIfReady() } }
    launch { f4.collect { v4 = it; emitIfReady() } }
}.filterNotNull()

fun <T1, T2, T3, T4, T5, R> combineLatestAny(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    f5: Flow<T5>,
    transform: (T1, T2, T3, T4, T5) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null
    var v5: T5? = null

    suspend fun emitIfReady() {
        val a = v1
        val b = v2
        val c = v3
        val d = v4
        val e = v5
        if (a != null && b != null && c != null && d != null && e != null) send(
            transform(
                a,
                b,
                c,
                d,
                e
            )
        ) else send(null)
    }

    launch { f1.collect { v1 = it; emitIfReady() } }
    launch { f2.collect { v2 = it; emitIfReady() } }
    launch { f3.collect { v3 = it; emitIfReady() } }
    launch { f4.collect { v4 = it; emitIfReady() } }
    launch { f5.collect { v5 = it; emitIfReady() } }
}.filterNotNull()

fun <T1, T2, T3, T4, T5, T6, R> combineLatestAny(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    f5: Flow<T5>,
    f6: Flow<T6>,
    transform: (T1, T2, T3, T4, T5, T6) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null
    var v5: T5? = null
    var v6: T6? = null

    suspend fun emitIfReady() {
        val a = v1
        val b = v2
        val c = v3
        val d = v4
        val e = v5
        val f = v6
        if (a != null && b != null && c != null && d != null && e != null && f != null) {
            send(transform(a, b, c, d, e, f))
        } else {
            send(null)
        }
    }

    launch { f1.collect { v1 = it; emitIfReady() } }
    launch { f2.collect { v2 = it; emitIfReady() } }
    launch { f3.collect { v3 = it; emitIfReady() } }
    launch { f4.collect { v4 = it; emitIfReady() } }
    launch { f5.collect { v5 = it; emitIfReady() } }
    launch { f6.collect { v6 = it; emitIfReady() } }
}.filterNotNull()

fun <T1, T2, T3, T4, T5, T6, T7, R> combineLatestAny(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    f5: Flow<T5>,
    f6: Flow<T6>,
    f7: Flow<T7>,
    transform: (T1, T2, T3, T4, T5, T6, T7) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null
    var v5: T5? = null
    var v6: T6? = null
    var v7: T7? = null

    suspend fun emitIfReady() {
        val a = v1
        val b = v2
        val c = v3
        val d = v4
        val e = v5
        val f = v6
        val g = v7
        if (a != null && b != null && c != null && d != null && e != null && f != null && g != null) {
            send(transform(a, b, c, d, e, f, g))
        } else {
            send(null)
        }
    }

    launch { f1.collect { v1 = it; emitIfReady() } }
    launch { f2.collect { v2 = it; emitIfReady() } }
    launch { f3.collect { v3 = it; emitIfReady() } }
    launch { f4.collect { v4 = it; emitIfReady() } }
    launch { f5.collect { v5 = it; emitIfReady() } }
    launch { f6.collect { v6 = it; emitIfReady() } }
    launch { f7.collect { v7 = it; emitIfReady() } }
}.filterNotNull()


