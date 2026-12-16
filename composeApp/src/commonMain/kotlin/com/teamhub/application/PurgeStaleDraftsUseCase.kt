package com.teamhub.application

import com.teamhub.domain.DraftMetadata
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.ports.DraftRepository
import com.teamhub.ports.TimeProvider

sealed interface PurgeStaleDraftsResult {
    data class Success(val purgedCount: Int) : PurgeStaleDraftsResult
    data class Error(val cause: String) : PurgeStaleDraftsResult
}

class PurgeStaleDraftsUseCase(
    private val draftRepository: DraftRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(maxAgeMillis: Long = DraftMetadata.DEFAULT_STALE_AGE_MILLIS): PurgeStaleDraftsResult {
        val threshold = timeProvider.nowEpochMillis() - maxAgeMillis
        return try {
            val count = draftRepository.deleteStaleDrafts(threshold)
            PurgeStaleDraftsResult.Success(count)
        } catch (failure: DraftPersistenceException) {
            PurgeStaleDraftsResult.Error(failure.message ?: "Failed to purge stale drafts.")
        }
    }
}