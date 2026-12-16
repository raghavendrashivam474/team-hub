package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.ports.SessionPersistenceException
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository

sealed interface RestoreSessionResult {
    data class Restored(val destination: NavigationDestination, val team: Team?, val screenContextJson: String?) : RestoreSessionResult
    data object FirstLaunch : RestoreSessionResult
    data class Fallback(val destination: NavigationDestination, val team: Team?, val reason: String) : RestoreSessionResult
    data class Error(val cause: String) : RestoreSessionResult
}

class RestoreSessionUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
) {
    suspend fun execute(): RestoreSessionResult {
        val currentTeam: Team? = try {
            teamRepository.getTeam()
        } catch (failure: TeamPersistenceException) {
            return RestoreSessionResult.Error(failure.message ?: "Failed to read team repository.")
        }

        val savedSession: SessionState? = try {
            sessionRepository.getSession()
        } catch (failure: SessionPersistenceException) {
            return RestoreSessionResult.Error(failure.message ?: "Failed to read session repository.")
        }

        if (savedSession == null) {
            return if (currentTeam != null) {
                RestoreSessionResult.Restored(NavigationDestination.WORKSPACE, currentTeam, null)
            } else {
                RestoreSessionResult.FirstLaunch
            }
        }

        // Validate destination against committed data
        return when (savedSession.lastDestination) {
            NavigationDestination.WORKSPACE -> {
                if (currentTeam != null && (savedSession.activeTeamId == null || savedSession.activeTeamId == currentTeam.id)) {
                    RestoreSessionResult.Restored(NavigationDestination.WORKSPACE, currentTeam, savedSession.screenContextJson)
                } else if (currentTeam != null) {
                    RestoreSessionResult.Fallback(
                        destination = NavigationDestination.WORKSPACE,
                        team = currentTeam,
                        reason = "Saved team ID did not match local team. Restored active local team.",
                    )
                } else {
                    RestoreSessionResult.Fallback(
                        destination = NavigationDestination.WELCOME,
                        team = null,
                        reason = "Session pointed to workspace, but no team exists.",
                    )
                }
            }
            NavigationDestination.CREATE_TEAM -> {
                RestoreSessionResult.Restored(NavigationDestination.CREATE_TEAM, currentTeam, savedSession.screenContextJson)
            }
            NavigationDestination.WELCOME -> {
                if (currentTeam != null) {
                    RestoreSessionResult.Restored(NavigationDestination.WORKSPACE, currentTeam, savedSession.screenContextJson)
                } else {
                    RestoreSessionResult.Restored(NavigationDestination.WELCOME, null, savedSession.screenContextJson)
                }
            }
        }
    }
}