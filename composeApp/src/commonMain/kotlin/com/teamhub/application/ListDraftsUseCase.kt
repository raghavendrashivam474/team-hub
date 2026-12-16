package com.teamhub.application

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftType
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.ports.DraftRepository

sealed interface ListDraftsResult {
    data class Success(val drafts: List<Draft>) : ListDraftsResult
    data class Error(val cause: String) : ListDraftsResult
}

class ListDraftsUseCase(
    private val draftRepository: DraftRepository,
) {
    suspend fun execute(type: DraftType? = null): ListDraftsResult = try {
        val list = draftRepository.listDrafts(type)
        ListDraftsResult.Success(list)
    } catch (failure: DraftPersistenceException) {
        ListDraftsResult.Error(failure.message ?: "Failed to list drafts.")
    }
}