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
        val allTeams: List<Team> = try {
            teamRepository.getAllTeams()
        } catch (failure: TeamPersistenceException) {
            return RestoreSessionResult.Error(failure.message ?: "Failed to read team repository.")
        }

        val savedSession: SessionState? = try {
            sessionRepository.getSession()
        } catch (failure: SessionPersistenceException) {
            return RestoreSessionResult.Error(failure.message ?: "Failed to read session repository.")
        }

        if (savedSession == null) {
            return if (allTeams.isNotEmpty()) {
                RestoreSessionResult.Restored(NavigationDestination.WORKSPACE, allTeams.last(), null)
            } else {
                RestoreSessionResult.FirstLaunch
            }
        }

        val activeTeam = savedSession.activeTeamId?.let { id ->
            allTeams.firstOrNull { it.id == id }
        }

        return when (savedSession.lastDestination) {
            NavigationDestination.WORKSPACE -> {
                if (activeTeam != null) {
                    RestoreSessionResult.Restored(NavigationDestination.WORKSPACE, activeTeam, savedSession.screenContextJson)
                } else if (allTeams.isNotEmpty()) {
                    RestoreSessionResult.Fallback(
                        destination = NavigationDestination.TEAM_SELECTION,
                        team = null,
                        reason = "Saved active team ID was not found among available teams. Navigating to team selection.",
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
                RestoreSessionResult.Restored(NavigationDestination.CREATE_TEAM, activeTeam ?: allTeams.lastOrNull(), savedSession.screenContextJson)
            }
            NavigationDestination.TEAM_SELECTION -> {
                if (allTeams.isEmpty()) {
                    RestoreSessionResult.Restored(NavigationDestination.WELCOME, null, savedSession.screenContextJson)
                } else {
                    RestoreSessionResult.Restored(NavigationDestination.TEAM_SELECTION, activeTeam, savedSession.screenContextJson)
                }
            }
            NavigationDestination.WELCOME -> {
                if (allTeams.isNotEmpty()) {
                    RestoreSessionResult.Restored(NavigationDestination.TEAM_SELECTION, null, savedSession.screenContextJson)
                } else {
                    RestoreSessionResult.Restored(NavigationDestination.WELCOME, null, savedSession.screenContextJson)
                }
            }
        }
    }
}
