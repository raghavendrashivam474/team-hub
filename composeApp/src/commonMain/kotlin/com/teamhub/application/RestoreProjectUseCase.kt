package com.teamhub.application

import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

sealed interface RestoreProjectResult {
    data class Success(val project: Project) : RestoreProjectResult
    data object AlreadyActive : RestoreProjectResult
    data object NotFound : RestoreProjectResult
    data object NoActiveTeam : RestoreProjectResult
    data object ActiveTeamNotFound : RestoreProjectResult
    data class PersistenceError(val cause: String) : RestoreProjectResult
}

class RestoreProjectUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(projectId: ProjectId): RestoreProjectResult {
        val session = sessionRepository.getSession() ?: return RestoreProjectResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return RestoreProjectResult.NoActiveTeam

        if (teamRepository.getTeamById(teamId) == null) {
            return RestoreProjectResult.ActiveTeamNotFound
        }

        val existing = projectRepository.getProjectById(teamId = teamId, projectId = projectId)
            ?: return RestoreProjectResult.NotFound

        if (existing.status == ProjectStatus.ACTIVE) {
            return RestoreProjectResult.AlreadyActive
        }

        val now = timeProvider.nowEpochMillis()
        val restored = existing.restored(now)

        return try {
            projectRepository.updateProject(restored)
            RestoreProjectResult.Success(restored)
        } catch (e: ProjectPersistenceException) {
            RestoreProjectResult.PersistenceError(e.message ?: "Failed to restore project")
        }
    }
}
