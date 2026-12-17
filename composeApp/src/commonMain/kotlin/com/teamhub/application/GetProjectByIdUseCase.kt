package com.teamhub.application

import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository

sealed interface GetProjectByIdResult {
    data class Success(val project: Project) : GetProjectByIdResult
    data object NotFound : GetProjectByIdResult
    data object NoActiveTeam : GetProjectByIdResult
    data object ActiveTeamNotFound : GetProjectByIdResult
    data class PersistenceError(val cause: String) : GetProjectByIdResult
}

class GetProjectByIdUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
) {
    suspend fun execute(projectId: ProjectId): GetProjectByIdResult {
        val session = sessionRepository.getSession() ?: return GetProjectByIdResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return GetProjectByIdResult.NoActiveTeam

        if (teamRepository.getTeamById(teamId) == null) {
            return GetProjectByIdResult.ActiveTeamNotFound
        }

        return try {
            val project = projectRepository.getProjectById(teamId = teamId, projectId = projectId)
            if (project != null) {
                GetProjectByIdResult.Success(project)
            } else {
                GetProjectByIdResult.NotFound
            }
        } catch (e: ProjectPersistenceException) {
            GetProjectByIdResult.PersistenceError(e.message ?: "Failed to retrieve project")
        }
    }
}
