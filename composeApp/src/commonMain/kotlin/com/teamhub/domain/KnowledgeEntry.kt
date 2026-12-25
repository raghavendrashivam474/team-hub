package com.teamhub.domain

/**
 * Immutable domain aggregate representing team-owned institutional knowledge.
 *
 * Core architectural principle:
 * A team's knowledge belongs to the team, not to any individual project.
 * It survives project lifecycles, archiving, and application restarts.
 */
data class KnowledgeEntry(
    val id: KnowledgeEntryId,
    val teamId: TeamId,
    val title: KnowledgeTitle,
    val content: KnowledgeContent,
    val category: KnowledgeCategory?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
) {
    init {
        require(createdAtEpochMillis > 0) { "createdAtEpochMillis must be positive." }
        require(updatedAtEpochMillis >= createdAtEpochMillis) {
            "updatedAtEpochMillis ($updatedAtEpochMillis) cannot be earlier than createdAtEpochMillis ($createdAtEpochMillis)."
        }
    }

    /**
     * Creates an updated representation preserving identity, team ownership, and original creation timestamp.
     */
    fun updated(
        title: KnowledgeTitle,
        content: KnowledgeContent,
        category: KnowledgeCategory?,
        updatedAtEpochMillis: Long,
    ): KnowledgeEntry {
        return copy(
            title = title,
            content = content,
            category = category,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }
}
