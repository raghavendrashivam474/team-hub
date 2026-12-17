package com.teamhub.adapters.persistence

import com.teamhub.db.Project_record
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.TeamId
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqlDelightProjectRepository(
    private val database: TeamHubDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ProjectRepository {

    override suspend fun createProject(project: Project): Unit = withContext(ioDispatcher) {
        try {
            database.teamHubDatabaseQueries.insertProject(
                id = project.id.value,
                team_id = project.teamId.value,
                name = project.name.value,
                description = project.description?.value,
                created_at_epoch_millis = project.createdAtEpochMillis,
                updated_at_epoch_millis = project.updatedAtEpochMillis,
                status = project.status.name,
            )
        } catch (cause: Throwable) {
            throw ProjectPersistenceException(
                message = "Failed to create project '${project.id.value}' for team '${project.teamId.value}'.",
                cause = cause,
            )
        }
    }

    override suspend fun getProjectsByTeam(
        teamId: TeamId,
        status: ProjectStatus,
    ): List<Project> = withContext(ioDispatcher) {
        try {
            val records = database.teamHubDatabaseQueries
                .selectProjectsByTeamAndStatus(
                    team_id = teamId.value,
                    status = status.name,
                )
                .executeAsList()
            records.map { it.toDomain() }
        } catch (cause: ProjectPersistenceException) {
            throw cause
        } catch (cause: Throwable) {
            throw ProjectPersistenceException(
                message = "Failed to query projects for team '${teamId.value}' with status '${status.name}'.",
                cause = cause,
            )
        }
    }

    override suspend fun getProjectById(
        teamId: TeamId,
        projectId: ProjectId,
    ): Project? = withContext(ioDispatcher) {
        try {
            val record = database.teamHubDatabaseQueries
                .selectProjectByIdAndTeam(
                    id = projectId.value,
                    team_id = teamId.value,
                )
                .executeAsOneOrNull()
            record?.toDomain()
        } catch (cause: ProjectPersistenceException) {
            throw cause
        } catch (cause: Throwable) {
            throw ProjectPersistenceException(
                message = "Failed to read project '${projectId.value}' for team '${teamId.value}'.",
                cause = cause,
            )
        }
    }

    override suspend fun updateProject(project: Project): Unit = withContext(ioDispatcher) {
        try {
            database.teamHubDatabaseQueries.updateProject(
                name = project.name.value,
                description = project.description?.value,
                updated_at_epoch_millis = project.updatedAtEpochMillis,
                status = project.status.name,
                id = project.id.value,
                team_id = project.teamId.value,
            )
        } catch (cause: Throwable) {
            throw ProjectPersistenceException(
                message = "Failed to update project '${project.id.value}' for team '${project.teamId.value}'.",
                cause = cause,
            )
        }
    }

    private fun Project_record.toDomain(): Project {
        val validatedName = ProjectName.from(name)
            ?: throw ProjectPersistenceException("Stored project record '$id' has an invalid blank name.")
        val parsedStatus = ProjectStatus.fromString(status)
            ?: throw ProjectPersistenceException("Stored project record '$id' has an unknown status '$status'.")

        return Project(
            id = ProjectId(id),
            teamId = TeamId(team_id),
            name = validatedName,
            description = ProjectDescription.fromNullable(description),
            createdAtEpochMillis = created_at_epoch_millis,
            updatedAtEpochMillis = updated_at_epoch_millis,
            status = parsedStatus,
        )
    }
}
