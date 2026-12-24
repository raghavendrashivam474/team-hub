package com.teamhub.adapters.persistence

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeContent
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.KnowledgeTitle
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
    fun migratesV1DatabaseToV4PreservingExistingTeamRecordAndEnablingAllDomains() = runTest {
        val tempFile = File.createTempFile("teamhub_migration_v1_v4_test_", ".db")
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

            // Step 2: Open with DesktopDatabaseDriverFactory migration logic (migrates 1 -> 2 -> 3 -> 4)
            val factory = DesktopDatabaseDriverFactory(tempFile)
            val driverV4 = factory.createDriver()
            val databaseV4 = TeamHubDatabase(driverV4)

            // Verify user_version was upgraded to 4
            val version = driverV4.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                parameters = 0,
            ).value
            assertEquals(4L, version)

            // Verify TH-01 legacy team is preserved and uncorrupted
            val teamRepoV4 = SqlDelightTeamRepository(databaseV4)
            val readTeam = teamRepoV4.getTeam()
            assertNotNull(readTeam)
            assertEquals(legacyTeam.id, readTeam.id)
            assertEquals(legacyTeam.name, readTeam.name)
            assertEquals(legacyTeam.description, readTeam.description)
            assertEquals(legacyTeam.createdAtEpochMillis, readTeam.createdAtEpochMillis)

            // Verify v2 tables (session and draft) function cleanly
            val sessionRepoV4 = SqlDelightSessionRepository(databaseV4)
            val session = SessionState(
                activeTeamId = legacyTeam.id,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 2_000L,
            )
            sessionRepoV4.saveSession(session)
            val readSession = sessionRepoV4.getSession()
            assertNotNull(readSession)
            assertEquals(legacyTeam.id, readSession.activeTeamId)

            val draftRepoV4 = SqlDelightDraftRepository(databaseV4)
            val draft = Draft(
                id = DraftId("draft-v4-001"),
                type = DraftType.TEAM_CREATION,
                payloadJson = """{"name":"New Builder"}""",
                metadata = DraftMetadata(createdAtEpochMillis = 3_000L, updatedAtEpochMillis = 3_000L, status = DraftStatus.SAVED),
            )
            draftRepoV4.saveDraft(draft)
            val readDraft = draftRepoV4.getDraft(draft.id)
            assertNotNull(readDraft)
            assertEquals(draft.id, readDraft.id)

            // Verify v3 table (project_record) functions cleanly under legacy team
            val projectRepoV4 = SqlDelightProjectRepository(databaseV4)
            val project = Project(
                id = ProjectId("project-v4-001"),
                teamId = legacyTeam.id,
                name = ProjectName.from("Telemetry Overhaul")!!,
                description = ProjectDescription.fromNullable("Migrated initiative."),
                createdAtEpochMillis = 4_000L,
                updatedAtEpochMillis = 4_000L,
                status = ProjectStatus.ACTIVE,
            )
            projectRepoV4.createProject(project)
            val readProject = projectRepoV4.getProjectById(legacyTeam.id, project.id)
            assertNotNull(readProject)
            assertEquals(project, readProject)

            // Verify v4 table (knowledge_entry_record) functions cleanly under legacy team
            val knowledgeRepoV4 = SqlDelightKnowledgeRepository(databaseV4)
            val entry = KnowledgeEntry(
                id = KnowledgeEntryId("ke-v4-001"),
                teamId = legacyTeam.id,
                title = KnowledgeTitle.from("Core Architecture Decisions")!!,
                content = KnowledgeContent.from("Hexagonal architecture standards across all milestones.")!!,
                category = KnowledgeCategory.DECISION,
                createdAtEpochMillis = 5_000L,
                updatedAtEpochMillis = 5_000L,
            )
            knowledgeRepoV4.createEntry(entry)
            val readEntry = knowledgeRepoV4.getEntryById(legacyTeam.id, entry.id)
            assertNotNull(readEntry)
            assertEquals(entry, readEntry)

            driverV4.close()
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun migratesV2DatabaseToV4PreservingTeamsSessionsAndDrafts() = runTest {
        val tempFile = File.createTempFile("teamhub_migration_v2_v4_test_", ".db")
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

            // Step 2: Open with DesktopDatabaseDriverFactory (migrates 2 -> 3 -> 4)
            val factory = DesktopDatabaseDriverFactory(tempFile)
            val driverV4 = factory.createDriver()
            val databaseV4 = TeamHubDatabase(driverV4)

            val version = driverV4.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                parameters = 0,
            ).value
            assertEquals(4L, version)

            // Verify pre-existing team records survive
            val teamRepoV4 = SqlDelightTeamRepository(databaseV4)
            val allTeams = teamRepoV4.getAllTeams()
            assertEquals(2, allTeams.size)
            assertEquals(teamA, allTeams[0])
            assertEquals(teamB, allTeams[1])

            // Verify pre-existing session survives
            val sessionRepoV4 = SqlDelightSessionRepository(databaseV4)
            val restoredSession = sessionRepoV4.getSession()
            assertNotNull(restoredSession)
            assertEquals(sessionV2.activeTeamId, restoredSession.activeTeamId)
            assertEquals(sessionV2.lastDestination, restoredSession.lastDestination)
            assertEquals(sessionV2.screenContextJson, restoredSession.screenContextJson)

            // Verify pre-existing draft survives
            val draftRepoV4 = SqlDelightDraftRepository(databaseV4)
            val restoredDraft = draftRepoV4.getDraft(draftV2.id)
            assertNotNull(restoredDraft)
            assertEquals(draftV2.id, restoredDraft.id)
            assertEquals(draftV2.payloadJson, restoredDraft.payloadJson)

            // Verify project operations work on migrated database
            val projectRepoV4 = SqlDelightProjectRepository(databaseV4)
            val projectA = Project(
                id = ProjectId("proj-migrated-a"),
                teamId = teamA.id,
                name = ProjectName.from("Alpha Initiative")!!,
                description = null,
                createdAtEpochMillis = 5_000L,
                updatedAtEpochMillis = 5_000L,
                status = ProjectStatus.ACTIVE,
            )
            projectRepoV4.createProject(projectA)
            assertEquals(1, projectRepoV4.getProjectsByTeam(teamA.id, ProjectStatus.ACTIVE).size)
            assertEquals(0, projectRepoV4.getProjectsByTeam(teamB.id, ProjectStatus.ACTIVE).size)

            // Verify knowledge operations work on migrated database
            val knowledgeRepoV4 = SqlDelightKnowledgeRepository(databaseV4)
            val entryA = KnowledgeEntry(
                id = KnowledgeEntryId("ke-migrated-a"),
                teamId = teamA.id,
                title = KnowledgeTitle.from("Alpha Architecture")!!,
                content = KnowledgeContent.from("Technical stack and operational runbook.")!!,
                category = KnowledgeCategory.TECHNICAL,
                createdAtEpochMillis = 6_000L,
                updatedAtEpochMillis = 6_000L,
            )
            knowledgeRepoV4.createEntry(entryA)
            assertEquals(1, knowledgeRepoV4.getEntriesByTeam(teamA.id).size)
            assertEquals(0, knowledgeRepoV4.getEntriesByTeam(teamB.id).size)

            driverV4.close()
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun migratesV3DatabaseToV4PreservingAllRecordsAndEnablingKnowledgeDomain() = runTest {
        val tempFile = File.createTempFile("teamhub_migration_v3_v4_test_", ".db")
        try {
            // Step 1: Create a genuine v3 database with team, session, draft, and project records
            val driverV3 = JdbcSqliteDriver("jdbc:sqlite:${tempFile.absolutePath}")
            driverV3.execute(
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
            driverV3.execute(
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
            driverV3.execute(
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
            driverV3.execute(
                null,
                """
                CREATE TABLE project_record (
                    id TEXT NOT NULL PRIMARY KEY,
                    team_id TEXT NOT NULL,
                    name TEXT NOT NULL,
                    description TEXT,
                    status TEXT NOT NULL,
                    created_at_epoch_millis INTEGER NOT NULL,
                    updated_at_epoch_millis INTEGER NOT NULL,
                    FOREIGN KEY (team_id) REFERENCES team_record(id) ON DELETE RESTRICT
                );
                """.trimIndent(),
                0,
            )
            driverV3.execute(
                null,
                """
                CREATE INDEX project_record_team_status_created
                    ON project_record(team_id, status, created_at_epoch_millis DESC);
                """.trimIndent(),
                0,
            )
            driverV3.execute(null, "PRAGMA user_version = 3;", 0)

            val teamV3 = Team(TeamId("team-v3-p"), TeamName.from("V3 Prime Team")!!, TeamDescription.fromNullable("Prime"), 1_000L)
            val teamRepoV3 = SqlDelightTeamRepository(TeamHubDatabase(driverV3))
            teamRepoV3.createTeam(teamV3)

            val projectRepoV3 = SqlDelightProjectRepository(TeamHubDatabase(driverV3))
            val projectV3 = Project(
                id = ProjectId("proj-v3-existing"),
                teamId = teamV3.id,
                name = ProjectName.from("Pre-existing V3 Project")!!,
                description = ProjectDescription.fromNullable("Created in schema v3"),
                createdAtEpochMillis = 2_000L,
                updatedAtEpochMillis = 2_000L,
                status = ProjectStatus.ACTIVE,
            )
            projectRepoV3.createProject(projectV3)
            driverV3.close()

            // Step 2: Open with DesktopDatabaseDriverFactory (migrates 3 -> 4)
            val factory = DesktopDatabaseDriverFactory(tempFile)
            val driverV4 = factory.createDriver()
            val databaseV4 = TeamHubDatabase(driverV4)

            val version = driverV4.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                parameters = 0,
            ).value
            assertEquals(4L, version)

            // Verify pre-existing team and project records survive
            val teamRepoV4 = SqlDelightTeamRepository(databaseV4)
            val projectRepoV4 = SqlDelightProjectRepository(databaseV4)

            val restoredTeam = teamRepoV4.getTeam()
            assertNotNull(restoredTeam)
            assertEquals(teamV3.id, restoredTeam.id)

            val restoredProject = projectRepoV4.getProjectById(teamV3.id, projectV3.id)
            assertNotNull(restoredProject)
            assertEquals(projectV3.name, restoredProject.name)
            assertEquals(projectV3.status, restoredProject.status)

            // Verify v4 knowledge domain functions
            val knowledgeRepoV4 = SqlDelightKnowledgeRepository(databaseV4)
            val entryV4 = KnowledgeEntry(
                id = KnowledgeEntryId("ke-v4-continuity"),
                teamId = teamV3.id,
                title = KnowledgeTitle.from("Continuity Playbook")!!,
                content = KnowledgeContent.from("Procedures for cross-sprint knowledge retention.")!!,
                category = KnowledgeCategory.PROCESS,
                createdAtEpochMillis = 3_000L,
                updatedAtEpochMillis = 3_000L,
            )
            knowledgeRepoV4.createEntry(entryV4)

            val entries = knowledgeRepoV4.getEntriesByTeam(teamV3.id)
            assertEquals(1, entries.size)
            assertEquals(entryV4, entries.first())

            driverV4.close()
        } finally {
            tempFile.delete()
        }
    }
}
