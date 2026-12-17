package com.teamhub.adapters.persistence

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.ProjectPersistenceException
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlDelightProjectRepositoryTest {

    private fun withTempDatabaseFile(block: suspend (File) -> Unit) = runTest {
        val tempDir = Files.createTempDirectory("teamhub-project-sqlite-test").toFile()
        val dbFile = File(tempDir, "teamhub-test.db")
        try {
            block(dbFile)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private suspend fun insertTestTeam(database: TeamHubDatabase, teamId: String, name: String): Team {
        val team = Team(
            id = TeamId(teamId),
            name = TeamName.from(name)!!,
            description = TeamDescription.fromNullable("Test team description"),
            createdAtEpochMillis = 1_000L,
        )
        SqlDelightTeamRepository(database).createTeam(team)
        return team
    }

    @Test
    fun emptyDatabaseReturnsEmptyListForTeamAndNullForId() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightProjectRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            assertEquals(0, repo.getProjectsByTeam(team.id, ProjectStatus.ACTIVE).size)
            assertEquals(0, repo.getProjectsByTeam(team.id, ProjectStatus.ARCHIVED).size)
            assertNull(repo.getProjectById(team.id, ProjectId("unknown-proj")))
        } finally {
            driver.close()
        }
    }

    @Test
    fun insertsAndRetrievesActiveProjectScopedToTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightProjectRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            val project = Project(
                id = ProjectId("proj-001"),
                teamId = team.id,
                name = ProjectName.from("Telemetry Pipeline")!!,
                description = ProjectDescription.fromNullable("Real-time telemetry ingestion system"),
                createdAtEpochMillis = 1_700_000_100_000L,
                updatedAtEpochMillis = 1_700_000_100_000L,
                status = ProjectStatus.ACTIVE,
            )

            repo.createProject(project)

            val retrieved = repo.getProjectById(team.id, project.id)
            assertNotNull(retrieved)
            assertEquals(project, retrieved)

            val list = repo.getProjectsByTeam(team.id, ProjectStatus.ACTIVE)
            assertEquals(1, list.size)
            assertEquals(project, list[0])
        } finally {
            driver.close()
        }
    }

    @Test
    fun supportsMultipleTeamsWithCompleteDataIsolation() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightProjectRepository(database)

            val teamAlpha = insertTestTeam(database, "team-alpha", "Team Alpha")
            val teamBeta = insertTestTeam(database, "team-beta", "Team Beta")

            val projA1 = Project(ProjectId("p-a1"), teamAlpha.id, ProjectName.from("Alpha Proj 1")!!, null, 1_000L, 1_000L, ProjectStatus.ACTIVE)
            val projA2 = Project(ProjectId("p-a2"), teamAlpha.id, ProjectName.from("Alpha Proj 2")!!, null, 2_000L, 2_000L, ProjectStatus.ACTIVE)
            val projB1 = Project(ProjectId("p-b1"), teamBeta.id, ProjectName.from("Beta Proj 1")!!, null, 3_000L, 3_000L, ProjectStatus.ACTIVE)

            repo.createProject(projA1)
            repo.createProject(projA2)
            repo.createProject(projB1)

            // Team Alpha sees only A2 (newest) and A1
            val alphaProjects = repo.getProjectsByTeam(teamAlpha.id, ProjectStatus.ACTIVE)
            assertEquals(2, alphaProjects.size)
            assertEquals(projA2, alphaProjects[0])
            assertEquals(projA1, alphaProjects[1])

            // Team Beta sees only B1
            val betaProjects = repo.getProjectsByTeam(teamBeta.id, ProjectStatus.ACTIVE)
            assertEquals(1, betaProjects.size)
            assertEquals(projB1, betaProjects[0])

            // Cross-team retrieval by ID MUST fail (return null)
            assertNull(repo.getProjectById(teamBeta.id, projA1.id))
            assertNull(repo.getProjectById(teamBeta.id, projA2.id))
            assertNull(repo.getProjectById(teamAlpha.id, projB1.id))
        } finally {
            driver.close()
        }
    }

    @Test
    fun updatesProjectNameDescriptionAndTimestampScopedToTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightProjectRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            val initial = Project(
                id = ProjectId("proj-mod"),
                teamId = team.id,
                name = ProjectName.from("Initial Name")!!,
                description = ProjectDescription.fromNullable("Initial Desc"),
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L,
                status = ProjectStatus.ACTIVE,
            )
            repo.createProject(initial)

            val updated = initial.renamed(
                name = ProjectName.from("Renamed Name")!!,
                description = ProjectDescription.fromNullable("Updated Desc"),
                updatedAtEpochMillis = 2_500L,
            )
            repo.updateProject(updated)

            val fetched = repo.getProjectById(team.id, initial.id)
            assertNotNull(fetched)
            assertEquals("Renamed Name", fetched.name.value)
            assertEquals("Updated Desc", fetched.description?.value)
            assertEquals(1_000L, fetched.createdAtEpochMillis)
            assertEquals(2_500L, fetched.updatedAtEpochMillis)
        } finally {
            driver.close()
        }
    }

    @Test
    fun archivesAndRestoresProjectAcrossLifecycle() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightProjectRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            val project = Project(
                id = ProjectId("proj-lifecycle"),
                teamId = team.id,
                name = ProjectName.from("Lifecycle Project")!!,
                description = null,
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L,
                status = ProjectStatus.ACTIVE,
            )
            repo.createProject(project)

            // Step 1: Archive
            val archived = project.archived(2_000L)
            repo.updateProject(archived)

            assertEquals(0, repo.getProjectsByTeam(team.id, ProjectStatus.ACTIVE).size)
            val archivedList = repo.getProjectsByTeam(team.id, ProjectStatus.ARCHIVED)
            assertEquals(1, archivedList.size)
            assertEquals(ProjectStatus.ARCHIVED, archivedList[0].status)
            assertEquals(2_000L, archivedList[0].updatedAtEpochMillis)

            // Step 2: Restore
            val restored = archived.restored(3_000L)
            repo.updateProject(restored)

            assertEquals(0, repo.getProjectsByTeam(team.id, ProjectStatus.ARCHIVED).size)
            val activeList = repo.getProjectsByTeam(team.id, ProjectStatus.ACTIVE)
            assertEquals(1, activeList.size)
            assertEquals(ProjectStatus.ACTIVE, activeList[0].status)
            assertEquals(3_000L, activeList[0].updatedAtEpochMillis)
        } finally {
            driver.close()
        }
    }

    @Test
    fun foreignKeyRejectsOrphanProjectWithNonExistentTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightProjectRepository(database)

            // Verify PRAGMA foreign_keys is actually 1
            val fkStatus = driver.executeQuery(
                identifier = null,
                sql = "PRAGMA foreign_keys;",
                mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                parameters = 0,
            ).value
            assertEquals(1L, fkStatus)

            val orphanProject = Project(
                id = ProjectId("orphan-proj-1"),
                teamId = TeamId("non-existent-team"),
                name = ProjectName.from("Orphan")!!,
                description = null,
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L,
                status = ProjectStatus.ACTIVE,
            )

            assertFailsWith<ProjectPersistenceException> {
                repo.createProject(orphanProject)
            }
        } finally {
            driver.close()
        }
    }

    @Test
    fun projectsSurviveDatabaseCloseAndReopenAcrossDriverLifecycles() = withTempDatabaseFile { dbFile ->
        val teamId = TeamId("team-persistent")
        val project = Project(
            id = ProjectId("p-survivor"),
            teamId = teamId,
            name = ProjectName.from("Durable Project")!!,
            description = ProjectDescription.fromNullable("Endures driver restarts"),
            createdAtEpochMillis = 1_700_000_000_000L,
            updatedAtEpochMillis = 1_700_000_000_000L,
            status = ProjectStatus.ACTIVE,
        )

        // Session 1: Create team and project, then close driver
        val driver1 = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val db1 = TeamHubDatabase(driver1)
            SqlDelightTeamRepository(db1).createTeam(Team(teamId, TeamName.from("Persistent Team")!!, null, 1_000L))
            SqlDelightProjectRepository(db1).createProject(project)
        } finally {
            driver1.close()
        }

        // Session 2: Reopen with new driver instance and verify project restored
        val driver2 = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val db2 = TeamHubDatabase(driver2)
            val repo2 = SqlDelightProjectRepository(db2)
            val restored = repo2.getProjectById(teamId, project.id)
            assertNotNull(restored)
            assertEquals(project, restored)
            val activeList = repo2.getProjectsByTeam(teamId, ProjectStatus.ACTIVE)
            assertEquals(1, activeList.size)
            assertEquals(project, activeList[0])
        } finally {
            driver2.close()
        }
    }
}
