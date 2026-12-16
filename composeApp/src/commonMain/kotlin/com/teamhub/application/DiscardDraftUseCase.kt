package com.teamhub.application

import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftType
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.ports.DraftRepository

sealed interface DiscardDraftResult {
    data object Success : DiscardDraftResult
    data class Error(val cause: String) : DiscardDraftResult
}

class DiscardDraftUseCase(
    private val draftRepository: DraftRepository,
) {
    suspend fun discardById(id: DraftId): DiscardDraftResult = try {
        draftRepository.deleteDraft(id)
        DiscardDraftResult.Success
    } catch (failure: DraftPersistenceException) {
        DiscardDraftResult.Error(failure.message ?: "Failed to discard draft.")
    }

    suspend fun discardByType(type: DraftType): DiscardDraftResult = try {
        draftRepository.deleteDraftsByType(type)
        DiscardDraftResult.Success
    } catch (failure: DraftPersistenceException) {
        DiscardDraftResult.Error(failure.message ?: "Failed to discard drafts of type.")
    }
}