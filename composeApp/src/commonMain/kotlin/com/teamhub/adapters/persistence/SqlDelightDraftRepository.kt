package com.teamhub.adapters.persistence

import com.teamhub.db.Draft_record
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.ports.DraftRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqlDelightDraftRepository(
    private val database: TeamHubDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DraftRepository {

    override suspend fun saveDraft(draft: Draft): Unit = withContext(ioDispatcher) {
        try {
            database.teamHubDatabaseQueries.insertOrUpdateDraft(
                id = draft.id.value,
                draft_type = draft.type.name,
                associated_record_id = draft.associatedRecordId,
                payload_json = draft.payloadJson,
                status = draft.metadata.status.name,
                created_at_epoch_millis = draft.metadata.createdAtEpochMillis,
                updated_at_epoch_millis = draft.metadata.updatedAtEpochMillis,
            )
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to persist draft '${draft.id.value}' to SQLite storage.",
                cause = cause,
            )
        }
    }

    override suspend fun getDraft(id: DraftId): Draft? = withContext(ioDispatcher) {
        try {
            val record = database.teamHubDatabaseQueries
                .selectDraftById(id.value)
                .executeAsOneOrNull()
            record?.toDomain()
        } catch (cause: DraftPersistenceException) {
            throw cause
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to read draft '${id.value}' from SQLite storage.",
                cause = cause,
            )
        }
    }

    override suspend fun getLatestDraftByType(type: DraftType): Draft? = withContext(ioDispatcher) {
        try {
            val record = database.teamHubDatabaseQueries
                .selectLatestDraftByType(type.name)
                .executeAsOneOrNull()
            record?.toDomain()
        } catch (cause: DraftPersistenceException) {
            throw cause
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to read latest draft of type '${type.name}'.",
                cause = cause,
            )
        }
    }

    override suspend fun getDraftByAssociatedRecord(associatedRecordId: String): Draft? = withContext(ioDispatcher) {
        try {
            val record = database.teamHubDatabaseQueries
                .selectDraftByAssociatedRecord(associatedRecordId)
                .executeAsOneOrNull()
            record?.toDomain()
        } catch (cause: DraftPersistenceException) {
            throw cause
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to read draft for associated record '$associatedRecordId'.",
                cause = cause,
            )
        }
    }

    override suspend fun listDrafts(type: DraftType?): List<Draft> = withContext(ioDispatcher) {
        try {
            val records = if (type == null) {
                database.teamHubDatabaseQueries.selectAllDrafts().executeAsList()
            } else {
                database.teamHubDatabaseQueries.selectDraftsByType(type.name).executeAsList()
            }
            records.mapNotNull { it.toDomainOrNull() }
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to list drafts from SQLite storage.",
                cause = cause,
            )
        }
    }

    override suspend fun deleteDraft(id: DraftId): Unit = withContext(ioDispatcher) {
        try {
            database.teamHubDatabaseQueries.deleteDraftById(id.value)
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to delete draft '${id.value}' from SQLite storage.",
                cause = cause,
            )
        }
    }

    override suspend fun deleteDraftsByType(type: DraftType): Unit = withContext(ioDispatcher) {
        try {
            database.teamHubDatabaseQueries.deleteDraftsByType(type.name)
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to delete drafts of type '${type.name}'.",
                cause = cause,
            )
        }
    }

    override suspend fun deleteStaleDrafts(olderThanEpochMillis: Long): Int = withContext(ioDispatcher) {
        try {
            val beforeCount = database.teamHubDatabaseQueries.selectAllDrafts().executeAsList().size
            database.teamHubDatabaseQueries.deleteStaleDrafts(olderThanEpochMillis)
            val afterCount = database.teamHubDatabaseQueries.selectAllDrafts().executeAsList().size
            beforeCount - afterCount
        } catch (cause: Throwable) {
            throw DraftPersistenceException(
                message = "Failed to delete stale drafts from SQLite storage.",
                cause = cause,
            )
        }
    }

    private fun Draft_record.toDomain(): Draft {
        val type = DraftType.fromString(draft_type)
            ?: throw DraftPersistenceException("Stored draft '$id' has an unknown draft type '$draft_type'.")
        val draftStatus = DraftStatus.fromString(status)
        return Draft(
            id = DraftId(id),
            type = type,
            associatedRecordId = associated_record_id,
            payloadJson = payload_json,
            metadata = DraftMetadata(
                createdAtEpochMillis = created_at_epoch_millis,
                updatedAtEpochMillis = updated_at_epoch_millis,
                status = draftStatus,
            ),
        )
    }

    private fun Draft_record.toDomainOrNull(): Draft? = try {
        toDomain()
    } catch (_: Throwable) {
        null
    }
}