package com.teamhub.adapters.persistence

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class DatabaseSchemaMigrationTest {

    @Test
    fun migratesV1DatabaseToV3PreservingExistingTeamRecordAndEnablingAllDomains() = runTest {
        val tempFile = File.createTempFile("teamhub_migration_v1_v3_test_", ".db")
        try {
            // Step 1: Create a genuine v1 database manually with only team_record
            val driverV1 = JdbcSqliteDriver("jdbc:sqlite:${tempFile.absolutePath}")
            driverV1.execute(
                null,
                """
                CREATE TABLE team_record (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    description TEXT,
                    created_at_epoch_millis INTEGER NOT NULL
                );
                """.trimIndent(),
                0,
            )
            driverV1.execute(null, "PRAGMA user_version = 1;", 0)

            // Insert TH-01 legacy team record
            val legacyTeam = Team(
                id = TeamId("team-legacy-001"),
                name = TeamName.from("Aryntra")!!,
                description = TeamDescription.fromNullable("TH-01 builder ecosystem"),
                createdAtEpochMillis = 1_700_000_000_000L,
            )
            val teamRepoV1 = SqlDelightTeamRepository(TeamHubDatabase(driverV1))
            teamRepoV1.createTeam(legacyTeam)
            driverV1.close()

            // Step 2: Open with DesktopDatabaseDriverFactory migration logic (migrates 1 -> 2 -> 3)
            val factory = DesktopDatabaseDriverFactory(tempFile)
            val driverV3 = factory.createDriver()
            val databaseV3 = TeamHubDatabase(driverV3)

            // Verify user_version was upgraded to 3
            val version = driverV3.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                parameters = 0,
            ).value
            assertEquals(3L, version)

            // Verify TH-01 legacy team is preserved and uncorrupted
            val teamRepoV3 = SqlDelightTeamRepository(databaseV3)
            val readTeam = teamRepoV3.getTeam()
            assertNotNull(readTeam)
            assertEquals(legacyTeam.id, readTeam.id)
            assertEquals(legacyTeam.name, readTeam.name)
            assertEquals(legacyTeam.description, readTeam.description)
            assertEquals(legacyTeam.createdAtEpochMillis, readTeam.createdAtEpochMillis)

            // Verify v2 tables (session and draft) function cleanly
            val sessionRepoV3 = SqlDelightSessionRepository(databaseV3)
            val session = SessionState(
                activeTeamId = legacyTeam.id,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 2_000L,
            )
            sessionRepoV3.saveSession(session)
            val readSession = sessionRepoV3.getSession()
            assertNotNull(readSession)
            assertEquals(legacyTeam.id, readSession.activeTeamId)

            val draftRepoV3 = SqlDelightDraftRepository(databaseV3)
            val draft = Draft(
                id = DraftId("draft-v3-001"),
                type = DraftType.TEAM_CREATION,
                payloadJson = """{"name":"New Builder"}""",
                metadata = DraftMetadata(createdAtEpochMillis = 3_000L, updatedAtEpochMillis = 3_000L, status = DraftStatus.SAVED),
            )
            draftRepoV3.saveDraft(draft)
            val readDraft = draftRepoV3.getDraft(draft.id)
            assertNotNull(readDraft)
            assertEquals(draft.id, readDraft.id)

            // Verify v3 table (project_record) functions cleanly under legacy team
            val projectRepoV3 = SqlDelightProjectRepository(databaseV3)
            val project = Project(
                id = ProjectId("project-v3-001"),
                teamId = legacyTeam.id,
                name = ProjectName.from("Telemetry Overhaul")!!,
                description = ProjectDescription.fromNullable("Migrated initiative."),
                createdAtEpochMillis = 4_000L,
                updatedAtEpochMillis = 4_000L,
                status = ProjectStatus.ACTIVE,
            )
            projectRepoV3.createProject(project)
            val readProject = projectRepoV3.getProjectById(legacyTeam.id, project.id)
            assertNotNull(readProject)
            assertEquals(project, readProject)

            driverV3.close()
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun migratesV2DatabaseToV3PreservingTeamsSessionsAndDrafts() = runTest {
        val tempFile = File.createTempFile("teamhub_migration_v2_v3_test_", ".db")
        try {
            // Step 1: Create a genuine v2 database with team_record, session_record, and draft_record
            val driverV2 = JdbcSqliteDriver("jdbc:sqlite:${tempFile.absolutePath}")
            driverV2.execute(
                null,
                """
                CREATE TABLE team_record (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    description TEXT,
                    created_at_epoch_millis INTEGER NOT NULL
                );
                """.trimIndent(),
                0,
            )
            driverV2.execute(
                null,
                """
                CREATE TABLE session_record (
                    id TEXT NOT NULL PRIMARY KEY,
                    active_team_id TEXT,
                    last_destination TEXT NOT NULL,
                    screen_context_json TEXT,
                    updated_at_epoch_millis INTEGER NOT NULL
                );
                """.trimIndent(),
                0,
            )
            driverV2.execute(
                null,
                """
                CREATE TABLE draft_record (
                    id TEXT NOT NULL PRIMARY KEY,
                    draft_type TEXT NOT NULL,
                    associated_record_id TEXT,
                    payload_json TEXT NOT NULL,
                    status TEXT NOT NULL,
                    created_at_epoch_millis INTEGER NOT NULL,
                    updated_at_epoch_millis INTEGER NOT NULL
                );
                """.trimIndent(),
                0,
            )
            driverV2.execute(null, "PRAGMA user_version = 2;", 0)

            val teamA = Team(TeamId("team-v2-a"), TeamName.from("V2 Team Alpha")!!, TeamDescription.fromNullable("Alpha"), 1_000L)
            val teamB = Team(TeamId("team-v2-b"), TeamName.from("V2 Team Beta")!!, null, 2_000L)
            val teamRepoV2 = SqlDelightTeamRepository(TeamHubDatabase(driverV2))
            teamRepoV2.createTeam(teamA)
            teamRepoV2.createTeam(teamB)

            val sessionRepoV2 = SqlDelightSessionRepository(TeamHubDatabase(driverV2))
            val sessionV2 = SessionState(teamA.id, NavigationDestination.WORKSPACE, """{"view":"overview"}""", 3_000L)
            sessionRepoV2.saveSession(sessionV2)

            val draftRepoV2 = SqlDelightDraftRepository(TeamHubDatabase(driverV2))
            val draftV2 = Draft(
                id = DraftId("draft-v2-pre"),
                type = DraftType.TEAM_CREATION,
                payloadJson = """{"name":"Pending V2 Team"}""",
                metadata = DraftMetadata(4_000L, 4_500L, DraftStatus.SAVED),
            )
            draftRepoV2.saveDraft(draftV2)
            driverV2.close()

            // Step 2: Open with DesktopDatabaseDriverFactory (migrates 2 -> 3)
            val factory = DesktopDatabaseDriverFactory(tempFile)
            val driverV3 = factory.createDriver()
            val databaseV3 = TeamHubDatabase(driverV3)

            val version = driverV3.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                parameters = 0,
            ).value
            assertEquals(3L, version)

            // Verify pre-existing team records survive
            val teamRepoV3 = SqlDelightTeamRepository(databaseV3)
            val allTeams = teamRepoV3.getAllTeams()
            assertEquals(2, allTeams.size)
            assertEquals(teamA, allTeams[0])
            assertEquals(teamB, allTeams[1])

            // Verify pre-existing session survives
            val sessionRepoV3 = SqlDelightSessionRepository(databaseV3)
            val restoredSession = sessionRepoV3.getSession()
            assertNotNull(restoredSession)
            assertEquals(sessionV2.activeTeamId, restoredSession.activeTeamId)
            assertEquals(sessionV2.lastDestination, restoredSession.lastDestination)
            assertEquals(sessionV2.screenContextJson, restoredSession.screenContextJson)

            // Verify pre-existing draft survives
            val draftRepoV3 = SqlDelightDraftRepository(databaseV3)
            val restoredDraft = draftRepoV3.getDraft(draftV2.id)
            assertNotNull(restoredDraft)
            assertEquals(draftV2.id, restoredDraft.id)
            assertEquals(draftV2.payloadJson, restoredDraft.payloadJson)

            // Verify project operations work on migrated database
            val projectRepoV3 = SqlDelightProjectRepository(databaseV3)
            val projectA = Project(
                id = ProjectId("proj-migrated-a"),
                teamId = teamA.id,
                name = ProjectName.from("Alpha Initiative")!!,
                description = null,
                createdAtEpochMillis = 5_000L,
                updatedAtEpochMillis = 5_000L,
                status = ProjectStatus.ACTIVE,
            )
            projectRepoV3.createProject(projectA)
            assertEquals(1, projectRepoV3.getProjectsByTeam(teamA.id, ProjectStatus.ACTIVE).size)
            assertEquals(0, projectRepoV3.getProjectsByTeam(teamB.id, ProjectStatus.ACTIVE).size)

            driverV3.close()
        } finally {
            tempFile.delete()
        }
    }
}
