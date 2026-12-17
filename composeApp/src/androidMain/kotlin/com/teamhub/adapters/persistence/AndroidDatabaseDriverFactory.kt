package com.teamhub.adapters.persistence

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.teamhub.db.TeamHubDatabase

/**
 * Android SQLite driver factory using [AndroidSqliteDriver].
 *
 * Persists data to the application's private SQLite database file (`teamhub.db`),
 * which survives activity recreation, force-stops, and device restarts.
 * Explicitly enables SQLite foreign key constraint enforcement in [onConfigure].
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
            callback = object : AndroidSqliteDriver.Callback(TeamHubDatabase.Schema) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    super.onConfigure(db)
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
    }
}
