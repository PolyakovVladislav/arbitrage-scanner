package dev.poliakov.arbitrage.notificationsApi.impl

import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import dev.poliakov.arbitrage.R

internal object Channels {

    fun getDefaultChannelId(context: Context) = context.getString(
        R.string.default_notification_channel_id,
    )

    fun getAlarmsChannelId(context: Context) = context.getString(
        R.string.alarm_notification_channel_id,
    )

    fun createDefaultChannelId(context: Context): NotificationChannelCompat {
        val defaultChannelId = getDefaultChannelId(context)
        val incompleteChannelName =
            context.getString(R.string.default_notification_channel_name)
        val defaultChannelDescription =
            context.getString(R.string.default_notification_channel_description)
        val defaultImportance = NotificationManagerCompat.IMPORTANCE_MAX

        return NotificationChannelCompat.Builder(
            defaultChannelId,
            defaultImportance,
        )
            .setName(incompleteChannelName)
            .setDescription(defaultChannelDescription)
            .build()
    }

    fun createAlarmsChannelId(context: Context): NotificationChannelCompat {
        val alarmsChannelId = getAlarmsChannelId(context)
        val incompleteChannelName = context.getString(R.string.alarm_notification_channel_name)
        val alarmChannelDescription =
            context.getString(R.string.alarm_notification_channel_description)
        val defaultImportance = NotificationManagerCompat.IMPORTANCE_MAX
        return NotificationChannelCompat.Builder(
            alarmsChannelId,
            defaultImportance,
        )
            .setName(incompleteChannelName)
            .setDescription(alarmChannelDescription)
            .build()
    }
}
