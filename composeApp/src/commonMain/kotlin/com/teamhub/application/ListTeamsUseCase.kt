package com.teamhub.application

import com.teamhub.domain.Team
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository

sealed interface ListTeamsResult {
    data class Success(val teams: List<Team>) : ListTeamsResult
    data class PersistenceError(val cause: String) : ListTeamsResult
}

class ListTeamsUseCase(
    private val teamRepository: TeamRepository,
) {
    suspend fun execute(): ListTeamsResult = try {
        val teams = teamRepository.getAllTeams()
        ListTeamsResult.Success(teams)
    } catch (failure: TeamPersistenceException) {
        ListTeamsResult.PersistenceError(failure.message ?: "Failed to list teams.")
    }
}
