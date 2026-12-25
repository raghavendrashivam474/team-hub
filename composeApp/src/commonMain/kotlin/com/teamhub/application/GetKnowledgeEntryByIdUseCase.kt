package com.teamhub.application

import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.ports.KnowledgePersistenceException
import com.teamhub.ports.KnowledgeRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository

sealed interface GetKnowledgeEntryByIdResult {
    data class Success(val entry: KnowledgeEntry) : GetKnowledgeEntryByIdResult
    data object NotFound : GetKnowledgeEntryByIdResult
    data object NoActiveTeam : GetKnowledgeEntryByIdResult
    data object ActiveTeamNotFound : GetKnowledgeEntryByIdResult
    data class PersistenceError(val cause: String) : GetKnowledgeEntryByIdResult
}

class GetKnowledgeEntryByIdUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val knowledgeRepository: KnowledgeRepository,
) {
    suspend fun execute(entryId: KnowledgeEntryId): GetKnowledgeEntryByIdResult {
        val session = sessionRepository.getSession() ?: return GetKnowledgeEntryByIdResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return GetKnowledgeEntryByIdResult.NoActiveTeam
        if (teamRepository.getTeamById(teamId) == null) {
            return GetKnowledgeEntryByIdResult.ActiveTeamNotFound
        }

        return try {
            val entry = knowledgeRepository.getEntryById(teamId = teamId, entryId = entryId)
            if (entry != null) {
                GetKnowledgeEntryByIdResult.Success(entry)
            } else {
                GetKnowledgeEntryByIdResult.NotFound
            }
        } catch (e: KnowledgePersistenceException) {
            GetKnowledgeEntryByIdResult.PersistenceError(e.message ?: "Failed to retrieve knowledge entry")
        }
    }
}
