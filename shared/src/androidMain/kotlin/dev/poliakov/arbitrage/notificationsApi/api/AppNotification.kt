package dev.poliakov.arbitrage.notificationsApi.api

import android.app.Notification


interface AppNotification {

    companion object {
        const val SERVICE_NOTIFICATION_ID = 1
    }

    fun getServiceNotification(): Notification
    fun showAlarmNotification(title: String, message: String, notificationId: Int)
}
