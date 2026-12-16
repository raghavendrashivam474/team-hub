package com.teamhub.application

import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository

sealed interface GetTeamByIdResult {
    data class Found(val team: Team) : GetTeamByIdResult
    data object NotFound : GetTeamByIdResult
    data class PersistenceError(val cause: String) : GetTeamByIdResult
}

class GetTeamByIdUseCase(
    private val teamRepository: TeamRepository,
) {
    suspend fun execute(id: TeamId): GetTeamByIdResult = try {
        val team = teamRepository.getTeamById(id)
        if (team != null) {
            GetTeamByIdResult.Found(team)
        } else {
            GetTeamByIdResult.NotFound
        }
    } catch (failure: TeamPersistenceException) {
        GetTeamByIdResult.PersistenceError(failure.message ?: "Failed to retrieve team by ID.")
    }
}
