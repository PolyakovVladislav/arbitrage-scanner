package dev.poliakov.arbitrage.notificationsApi.impl.impl

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationCompat.PRIORITY_DEFAULT
import androidx.core.app.NotificationManagerCompat
import dev.poliakov.arbitrage.MainActivity
import dev.poliakov.arbitrage.R
import dev.poliakov.arbitrage.notificationsApi.api.AppNotification
import dev.poliakov.arbitrage.notificationsApi.impl.Channels

class AppNotificationImpl(
    private val context: Context
) : AppNotification {

    override fun getServiceNotification(): Notification {
        val title = context.getString(R.string.arbitrage_service)
        return buildServiceNotification(
            context,
            title,
            title
        )
    }

    @SuppressLint("MissingPermission")
    override fun showAlarmNotification(title: String, message: String, notificationId: Int) {
        val notification = buildAlarmNotification(
            context,
            title,
            message
        )
        NotificationManagerCompat.from(context)
            .notify(notificationId, notification)
    }

    private fun buildServiceNotification(
        context: Context,
        title: String,
        message: String,
    ): Notification {
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            AppNotification.SERVICE_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return getBaseNotificationBuilder(
            context,
            title,
            message,
            Channels.getDefaultChannelId(context),
            PRIORITY_DEFAULT
        )
            .setGroupSummary(false)
            .setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)
            .setSilent(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun buildAlarmNotification(
        context: Context,
        title: String,
        message: String
    ): Notification {
        return getBaseNotificationBuilder(
            context,
            title,
            message,
            Channels.getAlarmsChannelId(context),
            PRIORITY_DEFAULT
        )
            .setGroupSummary(true)
            .build()
    }

    private fun getBaseNotificationBuilder(
        context: Context,
        title: String,
        message: String,
        channelId: String,
        priority: Int,
    ): NotificationCompat.Builder {
        val smallIcon = R.drawable.ic_notification_small

        return NotificationCompat.Builder(context, channelId).setContentText(message)
            .setSmallIcon(smallIcon).setPriority(priority)
            .setContentTitle(title)
            .setContentText(message)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
    }
}
