package com.teamhub.application

import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.ports.KnowledgePersistenceException
import com.teamhub.ports.KnowledgeRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository

sealed interface GetKnowledgeEntriesResult {
    data class Success(
        val entries: List<KnowledgeEntry>,
        val query: String?,
        val category: KnowledgeCategory?,
    ) : GetKnowledgeEntriesResult
    data object NoActiveTeam : GetKnowledgeEntriesResult
    data object ActiveTeamNotFound : GetKnowledgeEntriesResult
    data class PersistenceError(val cause: String) : GetKnowledgeEntriesResult
}

class GetKnowledgeEntriesUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val knowledgeRepository: KnowledgeRepository,
) {
    suspend fun execute(
        query: String? = null,
        category: KnowledgeCategory? = null,
    ): GetKnowledgeEntriesResult {
        val session = sessionRepository.getSession() ?: return GetKnowledgeEntriesResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return GetKnowledgeEntriesResult.NoActiveTeam
        if (teamRepository.getTeamById(teamId) == null) {
            return GetKnowledgeEntriesResult.ActiveTeamNotFound
        }

        val trimmedQuery = query?.trim()?.takeIf { it.isNotEmpty() }

        return try {
            val entries = if (trimmedQuery != null) {
                knowledgeRepository.searchEntries(
                    teamId = teamId,
                    query = trimmedQuery,
                    category = category,
                )
            } else {
                knowledgeRepository.getEntriesByTeam(
                    teamId = teamId,
                    category = category,
                )
            }
            GetKnowledgeEntriesResult.Success(
                entries = entries,
                query = trimmedQuery,
                category = category,
            )
        } catch (e: KnowledgePersistenceException) {
            GetKnowledgeEntriesResult.PersistenceError(e.message ?: "Failed to retrieve knowledge entries")
        }
    }
}
