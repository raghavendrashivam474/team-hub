package com.teamhub.adapters.persistence

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.ports.DraftPersistenceException
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SqlDelightDraftRepositoryTest {

    private fun createInMemoryDatabase(): Pair<JdbcSqliteDriver, TeamHubDatabase> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TeamHubDatabase.Schema.create(driver)
        return driver to TeamHubDatabase(driver)
    }

    private val sampleDraft = Draft(
        id = DraftId("draft-team-001"),
        type = DraftType.TEAM_CREATION,
        associatedRecordId = "team-rec-123",
        payloadJson = """{"name":"Apollo Builders","description":"An ecosystem"}""",
        metadata = DraftMetadata(
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_200L,
            status = DraftStatus.ACTIVE,
        ),
    )

    @Test
    fun returnsNullWhenDraftNotFound() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightDraftRepository(db)
            assertNull(repository.getDraft(DraftId("non-existent")))
        } finally {
            driver.close()
        }
    }

    @Test
    fun savesAndRetrievesDraftById() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightDraftRepository(db)
            repository.saveDraft(sampleDraft)

            val retrieved = repository.getDraft(sampleDraft.id)
            assertNotNull(retrieved)
            assertEquals(sampleDraft.id, retrieved.id)
            assertEquals(sampleDraft.type, retrieved.type)
            assertEquals(sampleDraft.associatedRecordId, retrieved.associatedRecordId)
            assertEquals(sampleDraft.payloadJson, retrieved.payloadJson)
            assertEquals(sampleDraft.metadata.status, retrieved.metadata.status)
            assertEquals(sampleDraft.metadata.createdAtEpochMillis, retrieved.metadata.createdAtEpochMillis)
            assertEquals(sampleDraft.metadata.updatedAtEpochMillis, retrieved.metadata.updatedAtEpochMillis)
        } finally {
            driver.close()
        }
    }

    @Test
    fun retrievesLatestDraftByType() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightDraftRepository(db)
            val older = sampleDraft.copy(
                id = DraftId("draft-old"),
                metadata = sampleDraft.metadata.copy(updatedAtEpochMillis = 1_000L),
            )
            val newer = sampleDraft.copy(
                id = DraftId("draft-new"),
                metadata = sampleDraft.metadata.copy(updatedAtEpochMillis = 2_000L),
            )

            repository.saveDraft(older)
            repository.saveDraft(newer)

            val latest = repository.getLatestDraftByType(DraftType.TEAM_CREATION)
            assertNotNull(latest)
            assertEquals(DraftId("draft-new"), latest.id)
        } finally {
            driver.close()
        }
    }

    @Test
    fun listsDraftsWithOptionalTypeFiltering() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightDraftRepository(db)
            val teamDraft = sampleDraft.copy(id = DraftId("draft-team"), type = DraftType.TEAM_CREATION)
            val projDraft = sampleDraft.copy(id = DraftId("draft-proj"), type = DraftType.PROJECT_CREATION)

            repository.saveDraft(teamDraft)
            repository.saveDraft(projDraft)

            assertEquals(2, repository.listDrafts().size)
            assertEquals(1, repository.listDrafts(DraftType.TEAM_CREATION).size)
            assertEquals(1, repository.listDrafts(DraftType.PROJECT_CREATION).size)
        } finally {
            driver.close()
        }
    }

    @Test
    fun deletesDraftByIdAndType() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightDraftRepository(db)
            repository.saveDraft(sampleDraft)
            assertNotNull(repository.getDraft(sampleDraft.id))

            repository.deleteDraft(sampleDraft.id)
            assertNull(repository.getDraft(sampleDraft.id))

            repository.saveDraft(sampleDraft)
            repository.deleteDraftsByType(DraftType.TEAM_CREATION)
            assertNull(repository.getDraft(sampleDraft.id))
        } finally {
            driver.close()
        }
    }

    @Test
    fun deletesStaleDraftsCorrectly() = runTest {
        val (driver, db) = createInMemoryDatabase()
        try {
            val repository = SqlDelightDraftRepository(db)
            val fresh = sampleDraft.copy(
                id = DraftId("draft-fresh"),
                metadata = sampleDraft.metadata.copy(updatedAtEpochMillis = 1_000_000L),
            )
            val stale = sampleDraft.copy(
                id = DraftId("draft-stale"),
                metadata = sampleDraft.metadata.copy(updatedAtEpochMillis = 500_000L),
            )

            repository.saveDraft(fresh)
            repository.saveDraft(stale)

            val purged = repository.deleteStaleDrafts(olderThanEpochMillis = 800_000L)
            assertEquals(1, purged)
            assertEquals(1, repository.listDrafts().size)
            assertEquals(DraftId("draft-fresh"), repository.listDrafts().first().id)
        } finally {
            driver.close()
        }
    }

    @Test
    fun persistsDraftsAcrossDriverRestart() = runTest {
        val tempFile = File.createTempFile("teamhub_draft_test_", ".db")
        try {
            val driver1 = JdbcSqliteDriver("jdbc:sqlite:${tempFile.absolutePath}")
            TeamHubDatabase.Schema.create(driver1)
            SqlDelightDraftRepository(TeamHubDatabase(driver1)).saveDraft(sampleDraft)
            driver1.close()

            val driver2 = JdbcSqliteDriver("jdbc:sqlite:${tempFile.absolutePath}")
            val repository2 = SqlDelightDraftRepository(TeamHubDatabase(driver2))
            val restored = repository2.getDraft(sampleDraft.id)
            driver2.close()

            assertNotNull(restored)
            assertEquals(sampleDraft.id, restored.id)
            assertEquals(sampleDraft.payloadJson, restored.payloadJson)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun mapsDriverErrorsToDraftPersistenceException() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            val repository = SqlDelightDraftRepository(TeamHubDatabase(driver))
            assertFailsWith<DraftPersistenceException> { repository.saveDraft(sampleDraft) }
            assertFailsWith<DraftPersistenceException> { repository.getDraft(sampleDraft.id) }
            assertFailsWith<DraftPersistenceException> { repository.listDrafts() }
            assertFailsWith<DraftPersistenceException> { repository.deleteDraft(sampleDraft.id) }
        } finally {
            driver.close()
        }
    }
}