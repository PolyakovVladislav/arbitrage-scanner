package dev.poliakov.arbitrage.scheduler

import android.content.Context
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration

interface SchedulerApi {

    fun schedule(
        context: Context,
        time: LocalDateTime,
        allowedWindow: Duration
    )

    fun cancelSchedule(context: Context)
}