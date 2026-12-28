package com.logmytravel.data.local

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.logmytravel.database.LogMyTravelDatabase

/**
 * Responsável pela criação do banco SQLite no iOS.
 */
class DatabaseDriverFactory {

    fun create(): LogMyTravelDatabase {
        val driver = NativeSqliteDriver(
            schema = LogMyTravelDatabase.Schema,
            name = "logmytravel.db"
        )

        return LogMyTravelDatabase(driver)
    }
}
