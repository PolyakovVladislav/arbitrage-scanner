@file:JvmName("UserPreferencesDataStoreAndroid")

package dev.poliakov.arbitrage.app.data.dataSource

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.dsl.module

private const val USER_PREFERENCES_FILE_NAME = "user_preferences.preferences_pb"

fun createAndroidUserPreferencesDataStore(context: Context): DataStore<Preferences> =
    createUserPreferencesDataStore(
        storage = OkioStorage(
            fileSystem = FileSystem.SYSTEM,
            serializer = PreferencesSerializer,
            producePath = {
                context.filesDir.resolve(USER_PREFERENCES_FILE_NAME).absolutePath.toPath()
            }
        )
    )

val androidUserPreferencesDataStoreModule = module {
    single<DataStore<Preferences>> { createAndroidUserPreferencesDataStore(get()) }
}
