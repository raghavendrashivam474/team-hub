package com.teamhub.ports

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftType

/**
 * Persistence port for durable, reusable draft management.
 */
interface DraftRepository {
    suspend fun saveDraft(draft: Draft)
    suspend fun getDraft(id: DraftId): Draft?
    suspend fun getLatestDraftByType(type: DraftType): Draft?
    suspend fun getDraftByAssociatedRecord(associatedRecordId: String): Draft?
    suspend fun listDrafts(type: DraftType? = null): List<Draft>
    suspend fun deleteDraft(id: DraftId)
    suspend fun deleteDraftsByType(type: DraftType)
    suspend fun deleteStaleDrafts(olderThanEpochMillis: Long): Int
}

/**
 * Technology-agnostic exception for draft persistence failures.
 */
class DraftPersistenceException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)