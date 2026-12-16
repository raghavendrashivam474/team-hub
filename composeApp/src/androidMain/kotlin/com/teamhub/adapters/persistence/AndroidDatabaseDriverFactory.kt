package com.teamhub.adapters.persistence

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.teamhub.db.TeamHubDatabase

/**
 * Android SQLite driver factory using [AndroidSqliteDriver].
 *
 * Persists data to the application's private SQLite database file (`teamhub.db`),
 * which survives activity recreation, force-stops, and device restarts.
 */
class AndroidDatabaseDriverFactory(
    private val context: Context,
    private val databaseName: String = "teamhub.db",
) : DatabaseDriverFactory {

    override fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(
            schema = TeamHubDatabase.Schema,
            context = context.applicationContext,
            name = databaseName,
        )
    }
}