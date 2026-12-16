package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.TeamId
import com.teamhub.ports.SessionPersistenceException
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TimeProvider

sealed interface SaveSessionResult {
    data class Success(val session: SessionState) : SaveSessionResult
    data class PersistenceError(val cause: String) : SaveSessionResult
}

class SaveSessionUseCase(
    private val sessionRepository: SessionRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(
        destination: NavigationDestination,
        activeTeamId: TeamId? = null,
        screenContextJson: String? = null,
    ): SaveSessionResult {
        val session = SessionState(
            activeTeamId = activeTeamId,
            lastDestination = destination,
            screenContextJson = screenContextJson,
            updatedAtEpochMillis = timeProvider.nowEpochMillis(),
        )
        return try {
            sessionRepository.saveSession(session)
            SaveSessionResult.Success(session)
        } catch (failure: SessionPersistenceException) {
            SaveSessionResult.PersistenceError(failure.message ?: "Failed to save session state.")
        }
    }
}