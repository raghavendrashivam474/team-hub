package com.teamhub.domain

/**
 * Explicit lifecycle status of a Project.
 *
 * TH-03 starts with ACTIVE and ARCHIVED states.
 */
enum class ProjectStatus {
    ACTIVE,
    ARCHIVED;

    /**
     * Checks if this status can transition to [target].
     * Status transition is valid only when moving between different states.
     */
    fun canTransitionTo(target: ProjectStatus): Boolean = this != target

    companion object {
        fun fromString(raw: String?): ProjectStatus? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}
