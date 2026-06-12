package dev.poliakov.arbitrage.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.AlarmManagerCompat
import dev.poliakov.arbitrage.extensions.toLocalInstant
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.service.ArbitrageService
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration

class SchedulerApiImpl : SchedulerApi, BroadcastReceiver() {

    companion object {
        const val REQUEST_CODE = 1
        const val ACTION = "ArbitrageSchedulerAction"
    }

    private val TAG = "Scheduler"

    override fun schedule(
        context: Context,
        time: LocalDateTime,
        allowedWindow: Duration
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val scheduleAt = time.toLocalInstant().toEpochMilliseconds()
        val intent = Intent(ACTION).apply {
            setClass(context, SchedulerApiImpl::class.java)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (allowedWindow.inWholeMilliseconds > 0) {
            scheduleWindowed(
                alarmManager,
                scheduleAt,
                allowedWindow.inWholeMilliseconds,
                pendingIntent
            )
        } else {
            scheduleExactAlarm(alarmManager, scheduleAt, pendingIntent)
        }
    }

    private fun scheduleWindowed(
        alarmManager: AlarmManager,
        scheduleAt: Long,
        windowLength: Long,
        pendingIntent: PendingIntent,
    ) {
        alarmManager.setWindow(
            AlarmManager.RTC_WAKEUP,
            scheduleAt,
            windowLength,
            pendingIntent,
        )
    }

    private fun scheduleExactAlarm(
        alarmManager: AlarmManager,
        scheduleAt: Long,
        pendingIntent: PendingIntent,
    ) {
        AlarmManagerCompat.setExactAndAllowWhileIdle(
            alarmManager,
            AlarmManager.RTC_WAKEUP,
            scheduleAt,
            pendingIntent,
        )
    }

    override fun onReceive(
        p0: Context?,
        p1: Intent?,
    ) {
        logDebug(TAG) { "onReceive: $p1" }
        if (p1?.action == ACTION) {
            logDebug(TAG) { "onReceive: action?.invoke()" }

            val serviceIntent = Intent(p0, ArbitrageService::class.java)
            val pendingIntent = PendingIntent.getForegroundService(
                p0,
                0,
                serviceIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            pendingIntent.send()
        }
    }

    override fun cancelSchedule(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(ACTION).apply {
            setClass(context, SchedulerApiImpl::class.java)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
