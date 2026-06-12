package dev.poliakov.arbitrage

import android.app.Application
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dev.poliakov.arbitrage.app.di.appKoinModules
import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.InitializeRemoteConfigUseCase
import dev.poliakov.arbitrage.notificationsApi.impl.extension.createAppNotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.component.KoinComponent
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import timber.log.Timber

class MainApp : Application(), KoinComponent {

    private val initializeRemoteConfigUseCase: InitializeRemoteConfigUseCase by inject()
    private val coroutineScope: CoroutineScope by inject()

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@MainApp)
            modules(appKoinModules)
            workManagerFactory()
        }

        FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled =
            BuildConfig.ENABLE_FIREBASE_LOGGING
        FirebaseApp.initializeApp(this)
        coroutineScope.launch {
            initializeRemoteConfigUseCase()
        }

        plantTimber()

        createNotificationChannels()
    }

    private fun plantTimber() {
        class CrashlyticsTree : Timber.Tree() {
            override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
                if (priority == Log.VERBOSE || priority == Log.DEBUG) return

                val crashlytics = FirebaseCrashlytics.getInstance()

                crashlytics.log("${tag ?: "NO_TAG"}: $message")

                if (t != null) {
                    crashlytics.recordException(t)
                }
            }
        }

        if (BuildConfig.DEBUG || BuildConfig.IS_STAGING || !BuildConfig.ENABLE_FIREBASE_LOGGING) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(CrashlyticsTree())
        }
    }

    private fun createNotificationChannels() {
        NotificationManagerCompat.from(this).createAppNotificationChannels(this)
    }

}


