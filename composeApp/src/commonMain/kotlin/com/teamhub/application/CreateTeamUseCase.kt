package com.teamhub.application

import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamName
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

/**
 * Explicit, understandable outcomes of team creation.
 * The UI never has to guess: every result state is represented.
 */
sealed interface CreateTeamResult {
    data class Success(val team: Team) : CreateTeamResult
    data class ValidationError(val error: TeamValidationError) : CreateTeamResult
    data class PersistenceError(val cause: String) : CreateTeamResult
}

enum class TeamValidationError {
    BLANK_TEAM_NAME,
}

/**
 * TH-01 use case: create the team and persist it locally.
 *
 * Rules:
 * - The team name must contain meaningful characters (blank names are rejected).
 * - Leading/trailing whitespace is normalized before validation and storage.
 * - Team identity and creation timestamp are generated internally.
 * - The team is persisted BEFORE success is reported.
 *   A persistence failure is never reported as success.
 */
class CreateTeamUseCase(
    private val teamRepository: TeamRepository,
    private val idGenerator: IdGenerator,
    private val timeProvider: TimeProvider,
) {

    suspend fun execute(
        rawName: String,
        rawDescription: String? = null,
    ): CreateTeamResult {
        val name = TeamName.from(rawName)
            ?: return CreateTeamResult.ValidationError(TeamValidationError.BLANK_TEAM_NAME)

        val description = TeamDescription.fromNullable(rawDescription)

        val team = Team(
            id = idGenerator.newTeamId(),
            name = name,
            description = description,
            createdAtEpochMillis = timeProvider.nowEpochMillis(),
        )

        return try {
            teamRepository.createTeam(team)
            CreateTeamResult.Success(team)
        } catch (failure: TeamPersistenceException) {
            CreateTeamResult.PersistenceError(failure.message ?: "The team could not be saved.")
        }
    }
}