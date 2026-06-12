package dev.poliakov.arbitrage.extensions

import kotlin.math.pow
import kotlin.math.round

fun Float.roundTo(decimals: Int): Float {
    val factor = 10.0.pow(decimals)
    return (round(this * factor) / factor).toFloat()
}

inline fun <T> Iterable<T>.sumOfFloat(selector: (T) -> Float): Float {
    var sum = 0f
    for (element in this) {
        sum += selector(element)
    }
    return sum
}


