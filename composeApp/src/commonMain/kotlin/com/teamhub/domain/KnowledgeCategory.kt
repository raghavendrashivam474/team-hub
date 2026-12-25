package com.teamhub.domain

/**
 * Controlled categorization classification for team knowledge entries.
 */
enum class KnowledgeCategory {
    GENERAL,
    TECHNICAL,
    DECISION,
    PROCESS,
    REFERENCE;

    companion object {
        fun fromString(raw: String?): KnowledgeCategory? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}
