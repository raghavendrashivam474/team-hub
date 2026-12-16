package com.teamhub.application

import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository

sealed interface UpdateTeamResult {
    data class Success(val updatedTeam: Team) : UpdateTeamResult
    data class ValidationError(val error: TeamValidationError) : UpdateTeamResult
    data object NotFound : UpdateTeamResult
    data class PersistenceError(val cause: String) : UpdateTeamResult
}

class UpdateTeamUseCase(
    private val teamRepository: TeamRepository,
) {
    suspend fun execute(
        id: TeamId,
        rawName: String,
        rawDescription: String?,
    ): UpdateTeamResult {
        val name = TeamName.from(rawName)
            ?: return UpdateTeamResult.ValidationError(TeamValidationError.BLANK_TEAM_NAME)
        val description = TeamDescription.fromNullable(rawDescription)

        val existingTeam = try {
            teamRepository.getTeamById(id)
        } catch (failure: TeamPersistenceException) {
            return UpdateTeamResult.PersistenceError(failure.message ?: "Failed to read team before update.")
        } ?: return UpdateTeamResult.NotFound

        val updatedTeam = existingTeam.copy(
            name = name,
            description = description,
        )

        return try {
            teamRepository.updateTeam(updatedTeam)
            UpdateTeamResult.Success(updatedTeam)
        } catch (failure: TeamPersistenceException) {
            UpdateTeamResult.PersistenceError(failure.message ?: "Failed to update team.")
        }
    }
}
