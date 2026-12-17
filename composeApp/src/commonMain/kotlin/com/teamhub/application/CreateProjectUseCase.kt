package com.teamhub.application

import com.teamhub.domain.Project
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

enum class ProjectValidationError {
    BLANK_PROJECT_NAME,
    PROJECT_NAME_TOO_LONG,
    PROJECT_DESCRIPTION_TOO_LONG,
}

sealed interface CreateProjectResult {
    data class Success(val project: Project) : CreateProjectResult
    data class ValidationError(val error: ProjectValidationError) : CreateProjectResult
    data object NoActiveTeam : CreateProjectResult
    data object ActiveTeamNotFound : CreateProjectResult
    data class PersistenceError(val cause: String) : CreateProjectResult
}

class CreateProjectUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
    private val idGenerator: IdGenerator,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(
        rawName: String,
        rawDescription: String? = null,
    ): CreateProjectResult {
        val session = sessionRepository.getSession() ?: return CreateProjectResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return CreateProjectResult.NoActiveTeam

        if (teamRepository.getTeamById(teamId) == null) {
            return CreateProjectResult.ActiveTeamNotFound
        }

        val trimmedName = rawName.trim()
        if (trimmedName.isEmpty()) {
            return CreateProjectResult.ValidationError(ProjectValidationError.BLANK_PROJECT_NAME)
        }
        if (trimmedName.length > ProjectName.MAX_LENGTH) {
            return CreateProjectResult.ValidationError(ProjectValidationError.PROJECT_NAME_TOO_LONG)
        }
        val name = ProjectName.from(rawName)
            ?: return CreateProjectResult.ValidationError(ProjectValidationError.BLANK_PROJECT_NAME)

        val trimmedDesc = rawDescription?.trim()
        if (trimmedDesc != null && trimmedDesc.length > ProjectDescription.MAX_LENGTH) {
            return CreateProjectResult.ValidationError(ProjectValidationError.PROJECT_DESCRIPTION_TOO_LONG)
        }
        val description = ProjectDescription.fromNullable(rawDescription)

        val now = timeProvider.nowEpochMillis()
        val project = Project(
            id = idGenerator.newProjectId(),
            teamId = teamId,
            name = name,
            description = description,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
            status = ProjectStatus.ACTIVE,
        )

        return try {
            projectRepository.createProject(project)
            CreateProjectResult.Success(project)
        } catch (e: ProjectPersistenceException) {
            CreateProjectResult.PersistenceError(e.message ?: "Failed to persist project")
        }
    }
}
