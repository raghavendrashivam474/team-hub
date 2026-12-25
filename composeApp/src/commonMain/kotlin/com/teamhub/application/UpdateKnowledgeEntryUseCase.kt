package com.teamhub.application

import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeContent
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.KnowledgeTitle
import com.teamhub.ports.KnowledgePersistenceException
import com.teamhub.ports.KnowledgeRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

sealed interface UpdateKnowledgeEntryResult {
    data class Success(val entry: KnowledgeEntry) : UpdateKnowledgeEntryResult
    data class ValidationError(val error: KnowledgeValidationError) : UpdateKnowledgeEntryResult
    data object NotFound : UpdateKnowledgeEntryResult
    data object NoActiveTeam : UpdateKnowledgeEntryResult
    data object ActiveTeamNotFound : UpdateKnowledgeEntryResult
    data class PersistenceError(val cause: String) : UpdateKnowledgeEntryResult
}

class UpdateKnowledgeEntryUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val knowledgeRepository: KnowledgeRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(
        entryId: KnowledgeEntryId,
        rawTitle: String,
        rawContent: String,
        category: KnowledgeCategory? = null,
    ): UpdateKnowledgeEntryResult {
        val session = sessionRepository.getSession() ?: return UpdateKnowledgeEntryResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return UpdateKnowledgeEntryResult.NoActiveTeam
        if (teamRepository.getTeamById(teamId) == null) {
            return UpdateKnowledgeEntryResult.ActiveTeamNotFound
        }

        val existing = knowledgeRepository.getEntryById(teamId = teamId, entryId = entryId)
            ?: return UpdateKnowledgeEntryResult.NotFound

        val trimmedTitle = rawTitle.trim()
        if (trimmedTitle.isEmpty()) {
            return UpdateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_TITLE)
        }
        if (trimmedTitle.length > KnowledgeTitle.MAX_LENGTH) {
            return UpdateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.TITLE_TOO_LONG)
        }
        val title = KnowledgeTitle.from(rawTitle)
            ?: return UpdateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_TITLE)

        val trimmedContent = rawContent.trim()
        if (trimmedContent.isEmpty()) {
            return UpdateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_CONTENT)
        }
        if (trimmedContent.length > KnowledgeContent.MAX_LENGTH) {
            return UpdateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.CONTENT_TOO_LONG)
        }
        val content = KnowledgeContent.from(rawContent)
            ?: return UpdateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_CONTENT)

        val now = timeProvider.nowEpochMillis()
        val updated = existing.updated(
            title = title,
            content = content,
            category = category,
            updatedAtEpochMillis = now,
        )

        return try {
            knowledgeRepository.updateEntry(updated)
            UpdateKnowledgeEntryResult.Success(updated)
        } catch (e: KnowledgePersistenceException) {
            UpdateKnowledgeEntryResult.PersistenceError(e.message ?: "Failed to update knowledge entry")
        }
    }
}
