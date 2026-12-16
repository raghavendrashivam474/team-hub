package com.teamhub.adapters.persistence

import app.cash.sqldelight.db.SqlDriver

/**
 * Platform boundary for constructing a SQLDelight [SqlDriver].
 *
 * Keeps platform-specific SQLite driver initialization isolated from
 * both the domain/application layers and the shared repository adapter.
 */
interface DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}