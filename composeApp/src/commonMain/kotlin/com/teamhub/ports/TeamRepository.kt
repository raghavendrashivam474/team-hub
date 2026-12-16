package com.teamhub.ports

import com.teamhub.domain.Team
import com.teamhub.domain.TeamId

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
     * Retained for single-team backward compatibility and fallback.
     * Implementations must report failure through [TeamPersistenceException].
     */
    suspend fun getTeam(): Team?

    /**
     * Returns all locally available teams ordered deterministically by creation time.
     * Implementations must report failure through [TeamPersistenceException].
     */
    suspend fun getAllTeams(): List<Team>

    /**
     * Retrieves a team by its unique [id], or null if not found.
     * Implementations must report failure through [TeamPersistenceException].
     */
    suspend fun getTeamById(id: TeamId): Team?

    /**
     * Updates an existing team's name and description.
     * Preserves identity (id) and creation timestamp.
     * Implementations must report failure through [TeamPersistenceException].
     */
    suspend fun updateTeam(team: Team)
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
