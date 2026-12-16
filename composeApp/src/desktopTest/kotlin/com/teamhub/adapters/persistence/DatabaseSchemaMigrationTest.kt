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
    fun migratesV1DatabaseToV2PreservingExistingTeamRecord() = runTest {
        val tempFile = File.createTempFile("teamhub_migration_test_", ".db")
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

            // Step 2: Open with DesktopDatabaseDriverFactory migration logic
            val factory = DesktopDatabaseDriverFactory(tempFile)
            val driverV2 = factory.createDriver()
            val databaseV2 = TeamHubDatabase(driverV2)

            // Verify user_version was upgraded to 2
            val version = driverV2.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                parameters = 0,
            ).value
            assertEquals(2L, version)

            // Verify TH-01 legacy team is preserved and uncorrupted
            val teamRepoV2 = SqlDelightTeamRepository(databaseV2)
            val readTeam = teamRepoV2.getTeam()
            assertNotNull(readTeam)
            assertEquals(legacyTeam.id, readTeam.id)
            assertEquals(legacyTeam.name, readTeam.name)
            assertEquals(legacyTeam.description, readTeam.description)
            assertEquals(legacyTeam.createdAtEpochMillis, readTeam.createdAtEpochMillis)

            // Verify new v2 tables (session_record and draft_record) function cleanly
            val sessionRepoV2 = SqlDelightSessionRepository(databaseV2)
            val session = SessionState(
                activeTeamId = legacyTeam.id,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 2_000L,
            )
            sessionRepoV2.saveSession(session)
            val readSession = sessionRepoV2.getSession()
            assertNotNull(readSession)
            assertEquals(legacyTeam.id, readSession.activeTeamId)

            val draftRepoV2 = SqlDelightDraftRepository(databaseV2)
            val draft = Draft(
                id = DraftId("draft-v2-001"),
                type = DraftType.TEAM_CREATION,
                payloadJson = """{"name":"New Builder"}""",
                metadata = DraftMetadata(createdAtEpochMillis = 3_000L, updatedAtEpochMillis = 3_000L, status = DraftStatus.SAVED),
            )
            draftRepoV2.saveDraft(draft)
            val readDraft = draftRepoV2.getDraft(draft.id)
            assertNotNull(readDraft)
            assertEquals(draft.id, readDraft.id)

            driverV2.close()
        } finally {
            tempFile.delete()
        }
    }
}