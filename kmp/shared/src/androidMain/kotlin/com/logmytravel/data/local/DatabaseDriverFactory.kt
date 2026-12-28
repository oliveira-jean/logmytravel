package com.logmytravel.data.local

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.logmytravel.database.LogMyTravelDatabase

/**
 * Responsável pela criação do banco SQLite no Android.
 */
class DatabaseDriverFactory(
    private val context: Context
) {

    fun create(): LogMyTravelDatabase {
        val driver = AndroidSqliteDriver(
            schema = LogMyTravelDatabase.Schema,
            context = context,
            name = "logmytravel.db"
        )

        return LogMyTravelDatabase(driver)
    }
}
