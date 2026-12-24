package com.teamhub.ports

import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.TeamId

/**
 * Persistence port (driven SPI) for team KnowledgeEntry aggregates.
 *
 * All operations are strictly team-scoped to enforce data isolation.
 * Implementations report failures via [KnowledgePersistenceException].
 */
interface KnowledgeRepository {
    /**
     * Persists a newly created knowledge entry.
     * Implementations must fail if an entry with the same ID already exists.
     */
    suspend fun createEntry(entry: KnowledgeEntry)

    /**
     * Retrieves an entry by [entryId] strictly within the context of [teamId].
     * Returns null if the entry does not exist or belongs to another team.
     */
    suspend fun getEntryById(
        teamId: TeamId,
        entryId: KnowledgeEntryId,
    ): KnowledgeEntry?

    /**
     * Returns all entries owned by [teamId], optionally filtered by [category],
     * ordered by [KnowledgeEntry.updatedAtEpochMillis] DESC.
     */
    suspend fun getEntriesByTeam(
        teamId: TeamId,
        category: KnowledgeCategory? = null,
    ): List<KnowledgeEntry>

    /**
     * Updates an existing entry's title, content, category, and update timestamp.
     * Enforces that the entry belongs to its declared [KnowledgeEntry.teamId].
     */
    suspend fun updateEntry(entry: KnowledgeEntry)

    /**
     * Deletes an entry by [entryId] strictly within [teamId].
     * Returns true if a record was deleted, false if not found.
     */
    suspend fun deleteEntry(
        teamId: TeamId,
        entryId: KnowledgeEntryId,
    ): Boolean

    /**
     * Searches entries owned by [teamId] matching [query] in title or content,
     * optionally filtered by [category], ordered by updatedAtEpochMillis DESC.
     */
    suspend fun searchEntries(
        teamId: TeamId,
        query: String,
        category: KnowledgeCategory? = null,
    ): List<KnowledgeEntry>
}

/**
 * Technology-agnostic persistence failure for Knowledge operations.
 */
class KnowledgePersistenceException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
