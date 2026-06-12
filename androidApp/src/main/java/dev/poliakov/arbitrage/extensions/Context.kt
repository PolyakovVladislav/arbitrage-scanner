package dev.poliakov.arbitrage.extensions

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

fun Context.toast(message: CharSequence): Toast {
    val toast = Toast.makeText(this, message, Toast.LENGTH_SHORT)
    toast.show()
    return toast
}

fun Context.toast(message: Int) =
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

fun Context.longToast(message: CharSequence) =
    Toast.makeText(this, message, Toast.LENGTH_LONG).show()

fun Context.longToast(message: Int) =
    Toast.makeText(this, message, Toast.LENGTH_LONG).show()

@SuppressLint("ObsoleteSdkInt")
fun Context.batteryOptimizationsIgnoringStatus(
    packageName: String
): BatteryOptimizationsStatus {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
        return BatteryOptimizationsStatus.OLD_ANDROID_API
    }

    val permissionResult = ContextCompat.checkSelfPermission(
        this,
        android.Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
    )

    if (permissionResult == PackageManager.PERMISSION_DENIED) {
        return BatteryOptimizationsStatus.PERMISSION_DENIED
    }

    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager?
        ?: return BatteryOptimizationsStatus.POWER_MANAGER_IS_NULL

    val isIgnoring = powerManager.isIgnoringBatteryOptimizations(packageName)

    return if (isIgnoring) {
        BatteryOptimizationsStatus.IGNORING
    } else {
        BatteryOptimizationsStatus.NOT_IGNORING
    }
}

fun Context.canPostNotifications(): Boolean {
    val nmEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        granted && nmEnabled
    } else {
        nmEnabled                              // до API 33 достаточно тумблера
    }
}

@SuppressLint("BatteryLife")
fun Context.startIntentRequestToIgnoreBatteryOptimization() {
    val packageName = packageName
    val wakelockTag = "dev.poliakov.arbitrage:LOCK"

    val wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
        .newWakeLock(1, wakelockTag)

    if (Build.MANUFACTURER.equals("Huawei", true)) {
        wakeLock.acquire(180000L)
    }

    when (batteryOptimizationsIgnoringStatus(packageName)) {
        BatteryOptimizationsStatus.IGNORING -> {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            startActivity(intent)
        }

        BatteryOptimizationsStatus.NOT_IGNORING -> {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:$packageName"))
                startActivity(intent)
            } catch (ex: ActivityNotFoundException) {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                startActivity(intent)
            }
        }

        BatteryOptimizationsStatus.POWER_MANAGER_IS_NULL -> {
        }

        BatteryOptimizationsStatus.OLD_ANDROID_API -> {
        }

        BatteryOptimizationsStatus.PERMISSION_DENIED -> {
        }
    }
    try {
        wakeLock.release()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

enum class BatteryOptimizationsStatus {
    IGNORING,
    NOT_IGNORING,
    POWER_MANAGER_IS_NULL,
    OLD_ANDROID_API,
    PERMISSION_DENIED
}


