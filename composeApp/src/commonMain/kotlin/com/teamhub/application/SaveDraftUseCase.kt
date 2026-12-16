package com.teamhub.application

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.ports.DraftRepository
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.TimeProvider

sealed interface SaveDraftResult {
    data class Success(val draft: Draft) : SaveDraftResult
    data class ValidationError(val message: String) : SaveDraftResult
    data class PersistenceError(val cause: String) : SaveDraftResult
}

class SaveDraftUseCase(
    private val draftRepository: DraftRepository,
    private val idGenerator: IdGenerator,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(
        draftId: DraftId? = null,
        type: DraftType,
        associatedRecordId: String? = null,
        payloadJson: String,
    ): SaveDraftResult {
        if (payloadJson.isBlank()) {
            return SaveDraftResult.ValidationError("Draft payload cannot be blank.")
        }

        val now = timeProvider.nowEpochMillis()
        val targetId = draftId ?: idGenerator.newDraftId()

        val draft = try {
            val existing = draftRepository.getDraft(targetId)
            if (existing != null) {
                existing.updateContent(payloadJson, now).markSaved(now)
            } else {
                Draft(
                    id = targetId,
                    type = type,
                    associatedRecordId = associatedRecordId,
                    payloadJson = payloadJson,
                    metadata = DraftMetadata(
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                        status = DraftStatus.SAVED,
                    ),
                )
            }
        } catch (failure: DraftPersistenceException) {
            return SaveDraftResult.PersistenceError(failure.message ?: "Failed to read draft storage.")
        }

        return try {
            draftRepository.saveDraft(draft)
            SaveDraftResult.Success(draft)
        } catch (failure: DraftPersistenceException) {
            SaveDraftResult.PersistenceError(failure.message ?: "Failed to save draft to storage.")
        }
    }
}