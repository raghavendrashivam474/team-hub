package com.teamhub.ports

import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.TeamId

/**
 * Persistence port (driven SPI) for Project entities.
 *
 * Every query and mutation is strictly scoped by [TeamId] to ensure data isolation.
 * Implementations must report failures through [ProjectPersistenceException].
 */
interface ProjectRepository {

    /**
     * Persists a newly created project.
     * Implementations must fail if a project with the same ID already exists.
     */
    suspend fun createProject(project: Project)

    /**
     * Returns all projects owned by [teamId] with the given [status], ordered newest first.
     */
    suspend fun getProjectsByTeam(
        teamId: TeamId,
        status: ProjectStatus,
    ): List<Project>

    /**
     * Retrieves an individual project by [projectId] strictly within the context of [teamId].
     * Returns null if the project does not exist or belongs to another team.
     */
    suspend fun getProjectById(
        teamId: TeamId,
        projectId: ProjectId,
    ): Project?

    /**
     * Updates an existing project's name, description, updated timestamp, and status.
     * Enforces that the project belongs to its declared [Project.teamId].
     */
    suspend fun updateProject(project: Project)
}

/**
 * Technology-agnostic persistence failure for Project operations.
 */
class ProjectPersistenceException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
