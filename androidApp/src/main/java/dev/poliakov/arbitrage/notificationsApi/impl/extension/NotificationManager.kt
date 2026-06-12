package dev.poliakov.arbitrage.notificationsApi.impl.extension

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import dev.poliakov.arbitrage.notificationsApi.impl.Channels

fun NotificationManagerCompat.createAppNotificationChannels(context: Context) {
    val defaultChannel = Channels.createDefaultChannelId(context)
    val alarmsChannel = Channels.createAlarmsChannelId(context)

    val channels = listOf(defaultChannel, alarmsChannel)
    createNotificationChannelsCompat(channels)
}
