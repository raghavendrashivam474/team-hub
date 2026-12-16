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
    fun emptyDatabaseReturnsNullForSingleTeamAndEmptyList() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val repository = SqlDelightTeamRepository(TeamHubDatabase(driver))
            assertNull(repository.getTeam())
            assertEquals(0, repository.getAllTeams().size)
            assertNull(repository.getTeamById(TeamId("unknown")))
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
    fun supportsMultipleTeamsCoexistingIndependently() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val repository = SqlDelightTeamRepository(TeamHubDatabase(driver))
            val teamA = Team(
                id = TeamId("team-a"),
                name = TeamName.from("Aryntra Core")!!,
                description = TeamDescription.fromNullable("Intelligent ecosystem"),
                createdAtEpochMillis = 1_000L,
            )
            val teamB = Team(
                id = TeamId("team-b"),
                name = TeamName.from("Apollo Builders")!!,
                description = TeamDescription.fromNullable("Lunar habitat team"),
                createdAtEpochMillis = 2_000L,
            )

            repository.createTeam(teamA)
            repository.createTeam(teamB)

            val allTeams = repository.getAllTeams()
            assertEquals(2, allTeams.size)
            assertEquals(teamA, allTeams[0])
            assertEquals(teamB, allTeams[1])

            // Retrieve specifically by ID
            assertEquals(teamA, repository.getTeamById(TeamId("team-a")))
            assertEquals(teamB, repository.getTeamById(TeamId("team-b")))
            assertNull(repository.getTeamById(TeamId("team-c")))
        } finally {
            driver.close()
        }
    }

    @Test
    fun updatingOneTeamPreservesIdentityAndDoesNotMutateOtherTeams() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val repository = SqlDelightTeamRepository(TeamHubDatabase(driver))
            val teamA = Team(
                id = TeamId("team-a"),
                name = TeamName.from("Alpha Guild")!!,
                description = TeamDescription.fromNullable("Alpha description"),
                createdAtEpochMillis = 1_000L,
            )
            val teamB = Team(
                id = TeamId("team-b"),
                name = TeamName.from("Beta Guild")!!,
                description = TeamDescription.fromNullable("Beta description"),
                createdAtEpochMillis = 2_000L,
            )

            repository.createTeam(teamA)
            repository.createTeam(teamB)

            // Update Team A
            val updatedTeamA = teamA.copy(
                name = TeamName.from("Alpha Prime Guild")!!,
                description = TeamDescription.fromNullable("Updated purpose"),
            )
            repository.updateTeam(updatedTeamA)

            // Verify Team A updated
            val fetchedA = repository.getTeamById(TeamId("team-a"))
            assertNotNull(fetchedA)
            assertEquals("Alpha Prime Guild", fetchedA.name.value)
            assertEquals("Updated purpose", fetchedA.description?.value)
            assertEquals(1_000L, fetchedA.createdAtEpochMillis)

            // Verify Team B is untouched (Data Isolation)
            val fetchedB = repository.getTeamById(TeamId("team-b"))
            assertNotNull(fetchedB)
            assertEquals(teamB, fetchedB)
        } finally {
            driver.close()
        }
    }

    @Test
    fun survivesFullDriverCloseAndReopenSimulatingApplicationRestartWithMultipleTeams() = withTempDatabaseFile { dbFile ->
        val teamA = Team(
            id = TeamId("team-restart-01"),
            name = TeamName.from("Enduring Team A")!!,
            description = TeamDescription.fromNullable("Persisted across restarts."),
            createdAtEpochMillis = 1_735_555_000_000L,
        )
        val teamB = Team(
            id = TeamId("team-restart-02"),
            name = TeamName.from("Enduring Team B")!!,
            description = null,
            createdAtEpochMillis = 1_735_556_000_000L,
        )

        // Session 1: Create teams and close driver
        val firstDriver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val firstRepo = SqlDelightTeamRepository(TeamHubDatabase(firstDriver))
            firstRepo.createTeam(teamA)
            firstRepo.createTeam(teamB)
        } finally {
            firstDriver.close()
        }

        // Session 2: Relaunch and restore both
        val secondDriver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val secondRepo = SqlDelightTeamRepository(TeamHubDatabase(secondDriver))
            val all = secondRepo.getAllTeams()
            assertEquals(2, all.size)
            assertEquals(teamA, all[0])
            assertEquals(teamB, all[1])
        } finally {
            secondDriver.close()
        }
    }

    @Test
    fun reportsPersistenceLayerFailuresAsTeamPersistenceException() = runTest {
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
            assertFailsWith<TeamPersistenceException> {
                repository.getAllTeams()
            }
            assertFailsWith<TeamPersistenceException> {
                repository.getTeamById(team.id)
            }
            assertFailsWith<TeamPersistenceException> {
                repository.updateTeam(team)
            }
        } finally {
            driver.close()
        }
    }
}
