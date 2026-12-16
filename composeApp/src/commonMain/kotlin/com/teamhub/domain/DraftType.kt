package com.teamhub.domain

/**
 * Identifies the domain kind for a reusable draft.
 *
 * Enables the draft foundation to support present (Team) and future
 * (Project, Task, Knowledge Document) editable records without
 * screen-specific table fragmentation.
 */
enum class DraftType {
    TEAM_CREATION,
    TEAM_EDIT,
    PROJECT_CREATION,
    KNOWLEDGE_DOCUMENT;

    companion object {
        fun fromString(raw: String?): DraftType? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}