package dev.poliakov.arbitrage.extensions

fun List<Double>.normalize(toMin: Double, toMax: Double): List<Double> {
    if (isEmpty()) return emptyList()
    val min = minOrNull()!!
    val max = maxOrNull()!!
    val range = max - min
    if (range == 0.0) return map { toMin }
    val scale = (toMax - toMin) / range
    return map { toMin + (it - min) * scale }
}

fun List<Float>.normalize(toMin: Float, toMax: Float): List<Float> {
    if (isEmpty()) return emptyList()
    val min = minOrNull()!!
    val max = maxOrNull()!!
    val range = max - min
    if (range == 0.0f) return map { toMin }
    val scale = (toMax - toMin) / range
    return map { toMin + (it - min) * scale }
}

fun List<Long>.normalizeLong(toMin: Double, toMax: Double): List<Double> {
    if (isEmpty()) return emptyList()
    val min = minOrNull()!!
    val max = maxOrNull()!!
    val range = max - min
    if (range == 0L) return map { toMin }
    val scale = (toMax - toMin) / range
    return map { toMin + (it - min) * scale }
}

fun List<Long>.normalizeLong(toMin: Float, toMax: Float): List<Float> {
    if (isEmpty()) return emptyList()
    val min = minOrNull()!!
    val max = maxOrNull()!!
    val range = max - min
    if (range == 0L) return map { toMin }
    val scale = (toMax - toMin) / range
    return map { toMin + (it - min) * scale }
}


