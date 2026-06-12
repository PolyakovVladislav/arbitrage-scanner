package dev.poliakov.arbitrage.utils

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

fun <T1, T2, R> combineLatest(
    f1: Flow<T1>,
    f2: Flow<T2>,
    transform: (T1?, T2?) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null

    launch {
        f1.collect {
            v1 = it
            send(transform(v1, v2))
        }
    }
    launch {
        f2.collect {
            v2 = it
            send(transform(v1, v2))
        }
    }
}

fun <T1, T2, T3, R> combineLatest(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    transform: (T1?, T2?, T3?) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null

    launch {
        f1.collect {
            v1 = it
            send(transform(v1, v2, v3))
        }
    }
    launch {
        f2.collect {
            v2 = it
            send(transform(v1, v2, v3))
        }
    }
    launch {
        f3.collect {
            v3 = it
            send(transform(v1, v2, v3))
        }
    }
}


fun <T1, T2, T3, T4, R> combineLatest(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    transform: (T1?, T2?, T3?, T4?) -> R
): Flow<R> = channelFlow {

    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null

    launch {
        f1.collect {
            v1 = it
            send(transform(v1, v2, v3, v4))
        }
    }
    launch {
        f2.collect {
            v2 = it
            send(transform(v1, v2, v3, v4))
        }
    }
    launch {
        f3.collect {
            v3 = it
            send(transform(v1, v2, v3, v4))
        }
    }
    launch {
        f4.collect {
            v4 = it
            send(transform(v1, v2, v3, v4))
        }
    }
}

fun <T1, T2, T3, T4, T5, R> combineLatest(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    f5: Flow<T5>,
    transform: (T1?, T2?, T3?, T4?, T5?) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null
    var v5: T5? = null

    launch {
        f1.collect {
            v1 = it
            send(transform(v1, v2, v3, v4, v5))
        }
    }
    launch {
        f2.collect {
            v2 = it
            send(transform(v1, v2, v3, v4, v5))
        }
    }
    launch {
        f3.collect {
            v3 = it
            send(transform(v1, v2, v3, v4, v5))
        }
    }
    launch {
        f4.collect {
            v4 = it
            send(transform(v1, v2, v3, v4, v5))
        }
    }
    launch {
        f5.collect {
            v5 = it
            send(transform(v1, v2, v3, v4, v5))
        }
    }
}

fun <T1, T2, T3, T4, T5, T6, R> combineLatest(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    f5: Flow<T5>,
    f6: Flow<T6>,
    transform: (T1?, T2?, T3?, T4?, T5?, T6?) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null
    var v5: T5? = null
    var v6: T6? = null

    launch {
        f1.collect {
            v1 = it
            send(transform(v1, v2, v3, v4, v5, v6))
        }
    }
    launch {
        f2.collect {
            v2 = it
            send(transform(v1, v2, v3, v4, v5, v6))
        }
    }
    launch {
        f3.collect {
            v3 = it
            send(transform(v1, v2, v3, v4, v5, v6))
        }
    }
    launch {
        f4.collect {
            v4 = it
            send(transform(v1, v2, v3, v4, v5, v6))
        }
    }
    launch {
        f5.collect {
            v5 = it
            send(transform(v1, v2, v3, v4, v5, v6))
        }
    }
    launch {
        f6.collect {
            v6 = it
            send(transform(v1, v2, v3, v4, v5, v6))
        }
    }
}

fun <T1, T2, T3, T4, T5, T6, T7, R> combineLatest(
    f1: Flow<T1>,
    f2: Flow<T2>,
    f3: Flow<T3>,
    f4: Flow<T4>,
    f5: Flow<T5>,
    f6: Flow<T6>,
    f7: Flow<T7>,
    transform: (T1?, T2?, T3?, T4?, T5?, T6?, T7?) -> R
): Flow<R> = channelFlow {
    var v1: T1? = null
    var v2: T2? = null
    var v3: T3? = null
    var v4: T4? = null
    var v5: T5? = null
    var v6: T6? = null
    var v7: T7? = null

    launch {
        f1.collect {
            v1 = it
            send(transform(v1, v2, v3, v4, v5, v6, v7))
        }
    }
    launch {
        f2.collect {
            v2 = it
            send(transform(v1, v2, v3, v4, v5, v6, v7))
        }
    }
    launch {
        f3.collect {
            v3 = it
            send(transform(v1, v2, v3, v4, v5, v6, v7))
        }
    }
    launch {
        f4.collect {
            v4 = it
            send(transform(v1, v2, v3, v4, v5, v6, v7))
        }
    }
    launch {
        f5.collect {
            v5 = it
            send(transform(v1, v2, v3, v4, v5, v6, v7))
        }
    }
    launch {
        f6.collect {
            v6 = it
            send(transform(v1, v2, v3, v4, v5, v6, v7))
        }
    }
    launch {
        f7.collect {
            v7 = it
            send(transform(v1, v2, v3, v4, v5, v6, v7))
        }
    }
}


