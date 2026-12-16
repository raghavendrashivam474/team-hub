package com.teamhub.adapters.persistence

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.teamhub.db.TeamHubDatabase
import java.io.File

/**
 * Windows Desktop SQLite driver factory using [JdbcSqliteDriver].
 *
 * Uses SQLite's `PRAGMA user_version` to initialize the schema once on first
 * creation and safely reopen the existing database across application restarts.
 */
class DesktopDatabaseDriverFactory(
    private val databaseFile: File = defaultDatabaseFile(),
) : DatabaseDriverFactory {

    override fun createDriver(): SqlDriver {
        val parent = databaseFile.parentFile
        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs() && !parent.exists()) {
                throw IllegalStateException("Unable to create database directory: ${parent.absolutePath}")
            }
        }

        val jdbcUrl = "jdbc:sqlite:${databaseFile.absolutePath}"
        val driver = JdbcSqliteDriver(jdbcUrl)
        initializeOrMigrate(driver)
        return driver
    }

    private fun initializeOrMigrate(driver: SqlDriver) {
        val currentVersion = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                val version = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                QueryResult.Value(version)
            },
            parameters = 0,
        ).value

        val schemaVersion = TeamHubDatabase.Schema.version
        if (currentVersion == 0L) {
            TeamHubDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA user_version = $schemaVersion;", 0)
        } else if (currentVersion < schemaVersion) {
            TeamHubDatabase.Schema.migrate(driver, currentVersion, schemaVersion)
            driver.execute(null, "PRAGMA user_version = $schemaVersion;", 0)
        }
    }

    companion object {
        fun defaultDatabaseFile(): File {
            val localAppData = System.getenv("LOCALAPPDATA")
                ?.takeIf { it.isNotBlank() }
                ?: File(System.getProperty("user.home"), "AppData/Local").absolutePath
            return File(localAppData, "TeamHub/teamhub.db")
        }
    }
}