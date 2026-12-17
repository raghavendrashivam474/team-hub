package com.teamhub.application

import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

sealed interface ArchiveProjectResult {
    data class Success(val project: Project) : ArchiveProjectResult
    data object AlreadyArchived : ArchiveProjectResult
    data object NotFound : ArchiveProjectResult
    data object NoActiveTeam : ArchiveProjectResult
    data object ActiveTeamNotFound : ArchiveProjectResult
    data class PersistenceError(val cause: String) : ArchiveProjectResult
}

class ArchiveProjectUseCase(
    private val sessionRepository: SessionRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun execute(projectId: ProjectId): ArchiveProjectResult {
        val session = sessionRepository.getSession() ?: return ArchiveProjectResult.NoActiveTeam
        val teamId = session.activeTeamId ?: return ArchiveProjectResult.NoActiveTeam

        if (teamRepository.getTeamById(teamId) == null) {
            return ArchiveProjectResult.ActiveTeamNotFound
        }

        val existing = projectRepository.getProjectById(teamId = teamId, projectId = projectId)
            ?: return ArchiveProjectResult.NotFound

        if (existing.status == ProjectStatus.ARCHIVED) {
            return ArchiveProjectResult.AlreadyArchived
        }

        val now = timeProvider.nowEpochMillis()
        val archived = existing.archived(now)

        return try {
            projectRepository.updateProject(archived)
            ArchiveProjectResult.Success(archived)
        } catch (e: ProjectPersistenceException) {
            ArchiveProjectResult.PersistenceError(e.message ?: "Failed to archive project")
        }
    }
}
