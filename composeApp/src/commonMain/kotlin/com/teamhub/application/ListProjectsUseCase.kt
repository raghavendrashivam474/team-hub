package com.teamhub.application

import com.teamhub.domain.Project
import com.teamhub.domain.ProjectStatus
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository

sealed interface ListProjectsResult {
    data class Success(
        val projects: List<Project>,
        val status: ProjectStatus,
    ) : ListProjectsResult
    data object NoActiveTeam : ListProjectsResult
    data object ActiveTeamNotFound : ListProjectsResult
    data class PersistenceError(val cause: String) : ListProjectsResult
}

class ListProjectsUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
) {
    suspend fun execute(status: ProjectStatus = ProjectStatus.ACTIVE): ListProjectsResult {
        val session = sessionRepository.getSession() ?: return ListProjectsResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return ListProjectsResult.NoActiveTeam

        if (teamRepository.getTeamById(teamId) == null) {
            return ListProjectsResult.ActiveTeamNotFound
        }

        return try {
            val projects = projectRepository.getProjectsByTeam(teamId = teamId, status = status)
            ListProjectsResult.Success(projects = projects, status = status)
        } catch (e: ProjectPersistenceException) {
            ListProjectsResult.PersistenceError(e.message ?: "Failed to list projects")
        }
    }
}
