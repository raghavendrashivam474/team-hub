package com.teamhub.domain

/**
 * The Project aggregate root — a scoped initiative owned by exactly one Team.
 *
 * Invariants:
 * - Owned by exactly one Team ([teamId]).
 * - Creation timestamp must not be negative.
 * - Updated timestamp must not precede creation timestamp.
 * - [id], [teamId], and [createdAtEpochMillis] are immutable after creation.
 */
data class Project(
    val id: ProjectId,
    val teamId: TeamId,
    val name: ProjectName,
    val description: ProjectDescription?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
) {
    init {
        require(createdAtEpochMillis >= 0) {
            "Project creation timestamp must not be negative."
        }
        require(updatedAtEpochMillis >= createdAtEpochMillis) {
            "Project updated timestamp ($updatedAtEpochMillis) cannot precede creation timestamp ($createdAtEpochMillis)."
        }
    }

    /**
     * Returns a copy of this Project with updated details and modification timestamp.
     */
    fun renamed(
        name: ProjectName,
        description: ProjectDescription?,
        updatedAtEpochMillis: Long,
    ): Project = copy(
        name = name,
        description = description,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

    /**
     * Transitions this Project to [ProjectStatus.ARCHIVED].
     */
    fun archived(updatedAtEpochMillis: Long): Project {
        check(status.canTransitionTo(ProjectStatus.ARCHIVED)) {
            "Cannot archive project '${id.value}' because it is already ARCHIVED."
        }
        return copy(
            status = ProjectStatus.ARCHIVED,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }

    /**
     * Transitions this Project back to [ProjectStatus.ACTIVE].
     */
    fun restored(updatedAtEpochMillis: Long): Project {
        check(status.canTransitionTo(ProjectStatus.ACTIVE)) {
            "Cannot restore project '${id.value}' because it is already ACTIVE."
        }
        return copy(
            status = ProjectStatus.ACTIVE,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }
}
