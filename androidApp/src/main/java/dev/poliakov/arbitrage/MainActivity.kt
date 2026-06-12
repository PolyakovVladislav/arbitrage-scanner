package dev.poliakov.arbitrage

import android.app.AlarmManager
import android.app.ForegroundServiceStartNotAllowedException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import dev.poliakov.arbitrage.app.App
import dev.poliakov.arbitrage.app.domain.useCases.TestUseCase
import dev.poliakov.arbitrage.extensions.BatteryOptimizationsStatus
import dev.poliakov.arbitrage.extensions.batteryOptimizationsIgnoringStatus
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.extensions.startIntentRequestToIgnoreBatteryOptimization
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.service.ArbitrageService
import dev.poliakov.ui.service.ServiceCannotBecomeForegroundException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private val testUseCase: TestUseCase by inject()

    private val viewModel: MainViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            App()
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        viewModel.fetchFundingsHistory()
    }

    override fun onStart() {
        super.onStart()
//        requestAlarmPermission()
        if (batteryOptimizationsIgnoringStatus(packageName) != BatteryOptimizationsStatus.IGNORING) {
            lifecycleScope.launch {
                if (viewModel.userPreferencesRepositoryFlow.first().lastBackgroundOptimizationRequestTimestamp + 604_800_000 < getCurrentTimestamp()) { // 7 days
                    startIntentRequestToIgnoreBatteryOptimization()
                    viewModel.updateRequestBatteryOptimizationTimestamp()
                }
            }
        }
//        if (canPostNotifications()) {
//            startForegroundService()
//        } else {
//            requestNotificationsPermission { startForegroundService() }
//        }
    }

    private fun requestNotificationsPermission(onPermissionGrant: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) {
                if (it) {
                    onPermissionGrant()
                }
            }.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                startActivity(intent)
            }
        }
    }

    //start beeing called each 2 seconds. Investigate and fix it.
    private fun startForegroundService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                lifecycleScope.launch {
                    viewModel.userPreferencesRepositoryFlow.collect {
                        if (it.backgroundDataFetching) {
                            ArbitrageService.startService(this@MainActivity)
                        }
                    }
                }
            } catch (e: ForegroundServiceStartNotAllowedException) {
                logError(TAG, e)
                throw e
            }
        } else {
            try {
                ArbitrageService.startService(this)
            } catch (e: ServiceCannotBecomeForegroundException) {
                logError(TAG, e)
                throw e
            }
        }
    }
}


