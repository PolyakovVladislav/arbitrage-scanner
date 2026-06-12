@file:JvmName("AppDatabaseAndroid")

package dev.poliakov.arbitrage.app.data.dataBase

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.koin.dsl.module

fun createAndroidDatabaseDriver(context: Context): SqlDriver {
    return AndroidSqliteDriver(
        schema = Database.Schema,
        context = context,
        name = "app_database.db"
    )
}

val androidDatabaseModule = module {
    single<SqlDriver> { createAndroidDatabaseDriver(get()) }
}
