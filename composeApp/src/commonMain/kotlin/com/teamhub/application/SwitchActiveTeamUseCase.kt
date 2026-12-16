package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.ports.SessionPersistenceException
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

sealed interface SwitchActiveTeamResult {
    data class Success(val team: Team, val session: SessionState) : SwitchActiveTeamResult
    data object TeamNotFound : SwitchActiveTeamResult
    data class PersistenceError(val cause: String) : SwitchActiveTeamResult
}

class SwitchActiveTeamUseCase(
    private val teamRepository: TeamRepository,
    private val sessionRepository: SessionRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(teamId: TeamId): SwitchActiveTeamResult {
        val targetTeam = try {
            teamRepository.getTeamById(teamId)
        } catch (failure: TeamPersistenceException) {
            return SwitchActiveTeamResult.PersistenceError(failure.message ?: "Failed to verify target team.")
        } ?: return SwitchActiveTeamResult.TeamNotFound

        val existingSession = try {
            sessionRepository.getSession()
        } catch (failure: SessionPersistenceException) {
            return SwitchActiveTeamResult.PersistenceError(failure.message ?: "Failed to read session.")
        }

        val updatedSession = existingSession?.withActiveTeam(
            teamId = teamId,
            nowEpochMillis = timeProvider.nowEpochMillis(),
        ) ?: SessionState(
            activeTeamId = teamId,
            lastDestination = NavigationDestination.WORKSPACE,
            screenContextJson = null,
            updatedAtEpochMillis = timeProvider.nowEpochMillis(),
        )

        return try {
            sessionRepository.saveSession(updatedSession)
            SwitchActiveTeamResult.Success(targetTeam, updatedSession)
        } catch (failure: SessionPersistenceException) {
            SwitchActiveTeamResult.PersistenceError(failure.message ?: "Failed to save updated session.")
        }
    }
}
