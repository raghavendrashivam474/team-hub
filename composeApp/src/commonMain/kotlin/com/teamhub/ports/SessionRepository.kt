package com.teamhub.ports

import com.teamhub.domain.SessionState

/**
 * Persistence port for saving and restoring user session context.
 */
interface SessionRepository {
    suspend fun saveSession(session: SessionState)
    suspend fun getSession(): SessionState?
    suspend fun clearSession()
}

/**
 * Technology-agnostic exception for session persistence failures.
 */
class SessionPersistenceException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)