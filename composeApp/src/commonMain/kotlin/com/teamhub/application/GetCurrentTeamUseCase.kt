package com.teamhub.application

import com.teamhub.domain.Team
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository

/**
 * Explicit outcomes of workspace restoration on launch.
 */
sealed interface CurrentTeamResult {
    data class Found(val team: Team) : CurrentTeamResult
    data object NoTeam : CurrentTeamResult
    data class Unavailable(val cause: String) : CurrentTeamResult
}

/**
 * TH-01 use case: restore the locally persisted team on application start.
 *
 * An empty database is the legitimate first-launch state (NoTeam),
 * while persistence failures are reported explicitly instead of being
 * silently treated as "no team".
 */
class GetCurrentTeamUseCase(
    private val teamRepository: TeamRepository,
) {

    suspend fun execute(): CurrentTeamResult = try {
        val team = teamRepository.getTeam()
        if (team != null) {
            CurrentTeamResult.Found(team)
        } else {
            CurrentTeamResult.NoTeam
        }
    } catch (failure: TeamPersistenceException) {
        CurrentTeamResult.Unavailable(failure.message ?: "Saved team data could not be read.")
    }
}