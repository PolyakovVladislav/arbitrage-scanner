package dev.poliakov.arbitrage.utils

internal inline fun <T> List<T>.replacingFirstMatch(
    replacement: T,
    predicate: (T) -> Boolean
): List<T> {
    val result = ArrayList<T>(size + 1)
    for (item in this) {
        if (predicate(item).not()) result.add(item)
    }
    result.add(replacement)
    return result
}
