package com.teamhub.application

import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeContent
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeTitle
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.KnowledgePersistenceException
import com.teamhub.ports.KnowledgeRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

enum class KnowledgeValidationError {
    BLANK_TITLE,
    TITLE_TOO_LONG,
    BLANK_CONTENT,
    CONTENT_TOO_LONG,
}

sealed interface CreateKnowledgeEntryResult {
    data class Success(val entry: KnowledgeEntry) : CreateKnowledgeEntryResult
    data class ValidationError(val error: KnowledgeValidationError) : CreateKnowledgeEntryResult
    data object NoActiveTeam : CreateKnowledgeEntryResult
    data object ActiveTeamNotFound : CreateKnowledgeEntryResult
    data class PersistenceError(val cause: String) : CreateKnowledgeEntryResult
}

class CreateKnowledgeEntryUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val knowledgeRepository: KnowledgeRepository,
    private val idGenerator: IdGenerator,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(
        rawTitle: String,
        rawContent: String,
        category: KnowledgeCategory? = null,
    ): CreateKnowledgeEntryResult {
        val session = sessionRepository.getSession() ?: return CreateKnowledgeEntryResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return CreateKnowledgeEntryResult.NoActiveTeam
        if (teamRepository.getTeamById(teamId) == null) {
            return CreateKnowledgeEntryResult.ActiveTeamNotFound
        }

        val trimmedTitle = rawTitle.trim()
        if (trimmedTitle.isEmpty()) {
            return CreateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_TITLE)
        }
        if (trimmedTitle.length > KnowledgeTitle.MAX_LENGTH) {
            return CreateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.TITLE_TOO_LONG)
        }
        val title = KnowledgeTitle.from(rawTitle)
            ?: return CreateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_TITLE)

        val trimmedContent = rawContent.trim()
        if (trimmedContent.isEmpty()) {
            return CreateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_CONTENT)
        }
        if (trimmedContent.length > KnowledgeContent.MAX_LENGTH) {
            return CreateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.CONTENT_TOO_LONG)
        }
        val content = KnowledgeContent.from(rawContent)
            ?: return CreateKnowledgeEntryResult.ValidationError(KnowledgeValidationError.BLANK_CONTENT)

        val now = timeProvider.nowEpochMillis()
        val entry = KnowledgeEntry(
            id = idGenerator.newKnowledgeEntryId(),
            teamId = teamId,
            title = title,
            content = content,
            category = category,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
        )

        return try {
            knowledgeRepository.createEntry(entry)
            CreateKnowledgeEntryResult.Success(entry)
        } catch (e: KnowledgePersistenceException) {
            CreateKnowledgeEntryResult.PersistenceError(e.message ?: "Failed to persist knowledge entry")
        }
    }
}
