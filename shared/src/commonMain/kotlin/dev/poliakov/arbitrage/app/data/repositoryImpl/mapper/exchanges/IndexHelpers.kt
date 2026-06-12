package dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.exchanges

internal inline fun <K, V> Iterable<V>.firstByKeyIndex(keySelector: (V) -> K?): HashMap<K, V> {
    val index = HashMap<K, V>()
    for (value in this) {
        val key = keySelector(value) ?: continue
        if (index.containsKey(key).not()) {
            index[key] = value
        }
    }
    return index
}
