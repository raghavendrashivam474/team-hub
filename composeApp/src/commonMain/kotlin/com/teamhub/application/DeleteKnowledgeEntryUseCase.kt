package com.teamhub.application

import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.ports.KnowledgePersistenceException
import com.teamhub.ports.KnowledgeRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository

sealed interface DeleteKnowledgeEntryResult {
    data class Success(val entryId: KnowledgeEntryId) : DeleteKnowledgeEntryResult
    data object NotFound : DeleteKnowledgeEntryResult
    data object NoActiveTeam : DeleteKnowledgeEntryResult
    data object ActiveTeamNotFound : DeleteKnowledgeEntryResult
    data class PersistenceError(val cause: String) : DeleteKnowledgeEntryResult
}

class DeleteKnowledgeEntryUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val knowledgeRepository: KnowledgeRepository,
) {
    suspend fun execute(entryId: KnowledgeEntryId): DeleteKnowledgeEntryResult {
        val session = sessionRepository.getSession() ?: return DeleteKnowledgeEntryResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return DeleteKnowledgeEntryResult.NoActiveTeam
        if (teamRepository.getTeamById(teamId) == null) {
            return DeleteKnowledgeEntryResult.ActiveTeamNotFound
        }

        return try {
            val deleted = knowledgeRepository.deleteEntry(teamId = teamId, entryId = entryId)
            if (deleted) {
                DeleteKnowledgeEntryResult.Success(entryId)
            } else {
                DeleteKnowledgeEntryResult.NotFound
            }
        } catch (e: KnowledgePersistenceException) {
            DeleteKnowledgeEntryResult.PersistenceError(e.message ?: "Failed to delete knowledge entry")
        }
    }
}
