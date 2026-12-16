package com.teamhub.adapters.persistence

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.TeamPersistenceException
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SqlDelightTeamRepositoryTest {

    private fun withTempDatabaseFile(block: suspend (File) -> Unit) = runTest {
        val tempDir = Files.createTempDirectory("teamhub-sqlite-test").toFile()
        val dbFile = File(tempDir, "teamhub-test.db")
        try {
            block(dbFile)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun emptyDatabaseReturnsNull() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val repository = SqlDelightTeamRepository(TeamHubDatabase(driver))
            assertNull(repository.getTeam())
        } finally {
            driver.close()
        }
    }

    @Test
    fun insertsAndRetrievesTeamWithAllFields() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val repository = SqlDelightTeamRepository(TeamHubDatabase(driver))
            val expected = Team(
                id = TeamId("team-101"),
                name = TeamName.from("Vanguard Engineering")!!,
                description = TeamDescription.fromNullable("Core platform builders."),
                createdAtEpochMillis = 1_735_000_000_000L,
            )

            repository.createTeam(expected)
            val restored = repository.getTeam()

            assertNotNull(restored)
            assertEquals(expected, restored)
        } finally {
            driver.close()
        }
    }

    @Test
    fun insertsAndRetrievesTeamWithoutDescription() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val repository = SqlDelightTeamRepository(TeamHubDatabase(driver))
            val expected = Team(
                id = TeamId("team-102"),
                name = TeamName.from("Minimalist Guild")!!,
                description = null,
                createdAtEpochMillis = 1_735_000_123_456L,
            )

            repository.createTeam(expected)
            val restored = repository.getTeam()

            assertNotNull(restored)
            assertEquals(expected, restored)
            assertNull(restored.description)
        } finally {
            driver.close()
        }
    }

    @Test
    fun survivesFullDriverCloseAndReopenSimulatingApplicationRestart() = withTempDatabaseFile { dbFile ->
        val expected = Team(
            id = TeamId("team-restart-01"),
            name = TeamName.from("Enduring Team")!!,
            description = TeamDescription.fromNullable("Persisted across process restarts."),
            createdAtEpochMillis = 1_735_555_000_000L,
        )

        // Session 1: Launch, create team, close driver (application exit)
        val firstDriver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val firstRepo = SqlDelightTeamRepository(TeamHubDatabase(firstDriver))
            firstRepo.createTeam(expected)
        } finally {
            firstDriver.close()
        }

        // Session 2: Relaunch against the same SQLite file, restore team
        val secondDriver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val secondRepo = SqlDelightTeamRepository(TeamHubDatabase(secondDriver))
            val restored = secondRepo.getTeam()
            assertNotNull(restored)
            assertEquals(expected, restored)
        } finally {
            secondDriver.close()
        }
    }

    @Test
    fun reportsPersistenceLayerFailuresAsTeamPersistenceException() = runTest {
        // A schema-less in-memory SQLite storage deterministically simulates a
        // genuine persistence-layer failure (uninitialized or corrupted local
        // storage). The adapter must surface it as TeamPersistenceException,
        // never as silent success.
        val driver = JdbcSqliteDriver("jdbc:sqlite::memory:")
        try {
            val repository = SqlDelightTeamRepository(TeamHubDatabase(driver))

            val team = Team(
                id = TeamId("team-err"),
                name = TeamName.from("Broken")!!,
                description = null,
                createdAtEpochMillis = 1_700_000_000_000L,
            )

            assertFailsWith<TeamPersistenceException> {
                repository.createTeam(team)
            }
            assertFailsWith<TeamPersistenceException> {
                repository.getTeam()
            }
        } finally {
            driver.close()
        }
    }
}
