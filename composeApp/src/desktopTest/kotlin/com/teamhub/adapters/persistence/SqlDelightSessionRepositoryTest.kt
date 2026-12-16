package com.teamhub.adapters.persistence

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.TeamId
import com.teamhub.ports.SessionPersistenceException
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SqlDelightSessionRepositoryTest {

    private fun createInMemoryDatabase(): Pair<JdbcSqliteDriver, TeamHubDatabase> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TeamHubDatabase.Schema.create(driver)
        return driver to TeamHubDatabase(driver)
    }

    @Test
    fun returnsNullWhenNoSessionSaved() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightSessionRepository(db)
            assertNull(repository.getSession())
        } finally {
            driver.close()
        }
    }

    @Test
    fun savesAndRetrievesSession() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightSessionRepository(db)
            val session = SessionState(
                activeTeamId = TeamId("team-001"),
                lastDestination = NavigationDestination.WORKSPACE,
                screenContextJson = """{"tab":"projects"}""",
                updatedAtEpochMillis = 1_700_000_000_000L,
            )

            repository.saveSession(session)
            val retrieved = repository.getSession()

            assertNotNull(retrieved)
            assertEquals(session.activeTeamId, retrieved.activeTeamId)
            assertEquals(session.lastDestination, retrieved.lastDestination)
            assertEquals(session.screenContextJson, retrieved.screenContextJson)
            assertEquals(session.updatedAtEpochMillis, retrieved.updatedAtEpochMillis)
        } finally {
            driver.close()
        }
    }

    @Test
    fun updatesExistingSessionOnSubsequentSave() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightSessionRepository(db)
            val initial = SessionState(
                activeTeamId = null,
                lastDestination = NavigationDestination.WELCOME,
                updatedAtEpochMillis = 1_000L,
            )
            val updated = SessionState(
                activeTeamId = TeamId("team-001"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 2_000L,
            )

            repository.saveSession(initial)
            repository.saveSession(updated)

            val retrieved = repository.getSession()
            assertNotNull(retrieved)
            assertEquals(TeamId("team-001"), retrieved.activeTeamId)
            assertEquals(NavigationDestination.WORKSPACE, retrieved.lastDestination)
            assertEquals(2_000L, retrieved.updatedAtEpochMillis)
        } finally {
            driver.close()
        }
    }

    @Test
    fun clearsSessionSuccessfully() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightSessionRepository(db)
            repository.saveSession(SessionState.defaultInitial(1_000L))
            assertNotNull(repository.getSession())

            repository.clearSession()
            assertNull(repository.getSession())
        } finally {
            driver.close()
        }
    }

    @Test
    fun persistsSessionAcrossDriverRestart() = runTest {
        val tempFile = File.createTempFile("teamhub_session_test_", ".db")
        try {
            val session = SessionState(
                activeTeamId = TeamId("team-restart-01"),
                lastDestination = NavigationDestination.CREATE_TEAM,
                updatedAtEpochMillis = 1_500L,
            )

            // Step 1: Write and close
            val driver1 = JdbcSqliteDriver("jdbc:sqlite:${tempFile.absolutePath}")
            TeamHubDatabase.Schema.create(driver1)
            SqlDelightSessionRepository(TeamHubDatabase(driver1)).saveSession(session)
            driver1.close()

            // Step 2: Reopen and read
            val driver2 = JdbcSqliteDriver("jdbc:sqlite:${tempFile.absolutePath}")
            val repository2 = SqlDelightSessionRepository(TeamHubDatabase(driver2))
            val restored = repository2.getSession()
            driver2.close()

            assertNotNull(restored)
            assertEquals(session.activeTeamId, restored.activeTeamId)
            assertEquals(session.lastDestination, restored.lastDestination)
            assertEquals(session.updatedAtEpochMillis, restored.updatedAtEpochMillis)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun mapsDriverErrorsToSessionPersistenceException() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY) // No schema created
        try {
            val repository = SqlDelightSessionRepository(TeamHubDatabase(driver))
            val session = SessionState.defaultInitial(1_000L)

            assertFailsWith<SessionPersistenceException> { repository.saveSession(session) }
            assertFailsWith<SessionPersistenceException> { repository.getSession() }
            assertFailsWith<SessionPersistenceException> { repository.clearSession() }
        } finally {
            driver.close()
        }
    }
}