package com.teamhub.ports

import com.teamhub.domain.Team

/**
 * Persistence port (driven adapter contract) for the Team aggregate.
 *
 * The domain and application layers know only this contract.
 * SQLDelight, SQLite, and platform drivers stay behind it.
 */
interface TeamRepository {

    /**
     * Persists a newly created Team.
     * Implementations must report failure through [TeamPersistenceException].
     */
    suspend fun createTeam(team: Team)

    /**
     * Returns the locally persisted Team, or null when no team exists yet.
     * Implementations must report failure through [TeamPersistenceException].
     */
    suspend fun getTeam(): Team?
}

/**
 * Technology-agnostic persistence failure.
 *
 * Adapters wrap their implementation-specific exceptions in this type so
 * SQLDelight/SQLite details never leak into the domain or application layers.
 */
class TeamPersistenceException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)