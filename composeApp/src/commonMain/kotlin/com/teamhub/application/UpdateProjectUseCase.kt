package com.teamhub.application

import com.teamhub.domain.Project
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectName
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

sealed interface UpdateProjectResult {
    data class Success(val project: Project) : UpdateProjectResult
    data class ValidationError(val error: ProjectValidationError) : UpdateProjectResult
    data object NotFound : UpdateProjectResult
    data object NoActiveTeam : UpdateProjectResult
    data object ActiveTeamNotFound : UpdateProjectResult
    data class PersistenceError(val cause: String) : UpdateProjectResult
}

class UpdateProjectUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(
        projectId: ProjectId,
        rawName: String,
        rawDescription: String? = null,
    ): UpdateProjectResult {
        val session = sessionRepository.getSession() ?: return UpdateProjectResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return UpdateProjectResult.NoActiveTeam

        if (teamRepository.getTeamById(teamId) == null) {
            return UpdateProjectResult.ActiveTeamNotFound
        }

        val existing = projectRepository.getProjectById(teamId = teamId, projectId = projectId)
            ?: return UpdateProjectResult.NotFound

        val trimmedName = rawName.trim()
        if (trimmedName.isEmpty()) {
            return UpdateProjectResult.ValidationError(ProjectValidationError.BLANK_PROJECT_NAME)
        }
        if (trimmedName.length > ProjectName.MAX_LENGTH) {
            return UpdateProjectResult.ValidationError(ProjectValidationError.PROJECT_NAME_TOO_LONG)
        }
        val name = ProjectName.from(rawName)
            ?: return UpdateProjectResult.ValidationError(ProjectValidationError.BLANK_PROJECT_NAME)

        val trimmedDesc = rawDescription?.trim()
        if (trimmedDesc != null && trimmedDesc.length > ProjectDescription.MAX_LENGTH) {
            return UpdateProjectResult.ValidationError(ProjectValidationError.PROJECT_DESCRIPTION_TOO_LONG)
        }
        val description = ProjectDescription.fromNullable(rawDescription)

        val now = timeProvider.nowEpochMillis()
        val updated = existing.renamed(
            name = name,
            description = description,
            updatedAtEpochMillis = now,
        )

        return try {
            projectRepository.updateProject(updated)
            UpdateProjectResult.Success(updated)
        } catch (e: ProjectPersistenceException) {
            UpdateProjectResult.PersistenceError(e.message ?: "Failed to update project")
        }
    }
}
