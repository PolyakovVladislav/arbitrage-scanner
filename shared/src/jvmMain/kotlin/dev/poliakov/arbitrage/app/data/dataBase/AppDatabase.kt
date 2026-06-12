@file:JvmName("AppDatabaseJvm")

package dev.poliakov.arbitrage.app.data.dataBase

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.koin.dsl.module
import java.io.File

private const val DB_NAME = "app_database.db"

fun createDesktopDatabaseDriver(): SqlDriver {
    val dbFile = File(System.getProperty("user.dir"), DB_NAME)
    val url = "jdbc:sqlite:${dbFile.absolutePath}"

    return if (dbFile.exists()) {
        JdbcSqliteDriver(url = url)
    } else {
        JdbcSqliteDriver(
            url = url,
            schema = Database.Schema
        )
    }
}

val desktopDatabaseModule = module {
    single<SqlDriver> { createDesktopDatabaseDriver() }
}
