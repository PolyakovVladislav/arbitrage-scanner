@file:OptIn(ExperimentalTime::class)

package dev.poliakov.arbitrage.extensions

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.ExperimentalTime

/**
 * Created by Vladislav Polyakov email(polyakov.vladislav94@gmail.com) on 04.05.2024.
 */

fun Instant.toLocalDateTime(): LocalDateTime {
    return toLocalDateTime(TimeZone.currentSystemDefault())
}

fun LocalDateTime.toLocalInstant(): Instant {
    return toInstant(TimeZone.currentSystemDefault())
}

fun Duration.plusLocaleDateTime(): LocalDateTime {
    return currentInstant.plus(this).toLocalDateTime()
}

fun LocalDateTime.plusDuration(duration: Duration): LocalDateTime {
    return this.toLocalInstant().plus(duration).toLocalDateTime()
}

fun LocalDateTime.minusDuration(duration: Duration): LocalDateTime {
    return this.toLocalInstant().minus(duration).toLocalDateTime()
}

val currentLocalDateTime: LocalDateTime
    get() = Clock.System.now().toLocalDateTime()

val currentInstant: Instant
    get() = Clock.System.now()

fun LocalDateTime.toEpochMilliseconds(): Long {
    return toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
}

fun Long.toLocalDateTime(): LocalDateTime {
    return Instant.fromEpochMilliseconds(this)
        .toLocalDateTime(TimeZone.currentSystemDefault())
}


