package com.teamhub.application

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftType
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.ports.DraftRepository

sealed interface GetDraftResult {
    data class Found(val draft: Draft) : GetDraftResult
    data object NotFound : GetDraftResult
    data class Error(val cause: String) : GetDraftResult
}

class GetDraftUseCase(
    private val draftRepository: DraftRepository,
) {
    suspend fun getById(id: DraftId): GetDraftResult = try {
        val draft = draftRepository.getDraft(id)
        if (draft != null) GetDraftResult.Found(draft) else GetDraftResult.NotFound
    } catch (failure: DraftPersistenceException) {
        GetDraftResult.Error(failure.message ?: "Failed to load draft.")
    }

    suspend fun getLatestByType(type: DraftType): GetDraftResult = try {
        val draft = draftRepository.getLatestDraftByType(type)
        if (draft != null) GetDraftResult.Found(draft) else GetDraftResult.NotFound
    } catch (failure: DraftPersistenceException) {
        GetDraftResult.Error(failure.message ?: "Failed to load draft by type.")
    }

    suspend fun getByAssociatedRecord(recordId: String): GetDraftResult = try {
        val draft = draftRepository.getDraftByAssociatedRecord(recordId)
        if (draft != null) GetDraftResult.Found(draft) else GetDraftResult.NotFound
    } catch (failure: DraftPersistenceException) {
        GetDraftResult.Error(failure.message ?: "Failed to load draft by associated record.")
    }
}