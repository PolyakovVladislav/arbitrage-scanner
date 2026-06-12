@file:JvmName("UserPreferencesDataStoreJvm")

package dev.poliakov.arbitrage.app.data.dataSource

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.dsl.module
import java.io.File

private const val USER_PREFERENCES_FILE_NAME = "user_preferences.preferences_pb"

fun createDesktopUserPreferencesDataStore(): DataStore<Preferences> =
    createUserPreferencesDataStore(
        storage = OkioStorage(
            fileSystem = FileSystem.SYSTEM,
            serializer = PreferencesSerializer,
            producePath = {
                File(
                    System.getProperty("user.dir"),
                    USER_PREFERENCES_FILE_NAME
                ).absolutePath.toPath()
            }
        )
    )

val desktopUserPreferencesDataStoreModule = module {
    single<DataStore<Preferences>> { createDesktopUserPreferencesDataStore() }
}
