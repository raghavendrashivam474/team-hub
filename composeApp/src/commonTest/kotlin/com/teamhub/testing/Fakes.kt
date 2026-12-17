package com.teamhub.testing

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftType
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.ports.DraftRepository
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.ports.ProjectRepository
import com.teamhub.ports.SessionPersistenceException
import com.teamhub.ports.SessionRepository
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

class FakeTeamRepository : TeamRepository {
    val storedTeams = mutableListOf<Team>()
    var failureOnWrite: TeamPersistenceException? = null
    var failureOnRead: TeamPersistenceException? = null

    override suspend fun createTeam(team: Team) {
        failureOnWrite?.let { throw it }
        storedTeams.add(team)
    }

    override suspend fun getTeam(): Team? {
        failureOnRead?.let { throw it }
        return storedTeams.lastOrNull()
    }

    override suspend fun getAllTeams(): List<Team> {
        failureOnRead?.let { throw it }
        return storedTeams.sortedBy { it.createdAtEpochMillis }.toList()
    }

    override suspend fun getTeamById(id: TeamId): Team? {
        failureOnRead?.let { throw it }
        return storedTeams.firstOrNull { it.id == id }
    }

    override suspend fun updateTeam(team: Team) {
        failureOnWrite?.let { throw it }
        val index = storedTeams.indexOfFirst { it.id == team.id }
        if (index != -1) {
            storedTeams[index] = team
        } else {
            storedTeams.add(team)
        }
    }
}

class FakeSessionRepository : SessionRepository {
    var storedSession: SessionState? = null
    var failureOnWrite: SessionPersistenceException? = null
    var failureOnRead: SessionPersistenceException? = null

    override suspend fun saveSession(session: SessionState) {
        failureOnWrite?.let { throw it }
        storedSession = session
    }

    override suspend fun getSession(): SessionState? {
        failureOnRead?.let { throw it }
        return storedSession
    }

    override suspend fun clearSession() {
        failureOnWrite?.let { throw it }
        storedSession = null
    }
}

class FakeDraftRepository : DraftRepository {
    val storedDrafts = mutableMapOf<DraftId, Draft>()
    var failureOnWrite: DraftPersistenceException? = null
    var failureOnRead: DraftPersistenceException? = null

    override suspend fun saveDraft(draft: Draft) {
        failureOnWrite?.let { throw it }
        storedDrafts[draft.id] = draft
    }

    override suspend fun getDraft(id: DraftId): Draft? {
        failureOnRead?.let { throw it }
        return storedDrafts[id]
    }

    override suspend fun getLatestDraftByType(type: DraftType): Draft? {
        failureOnRead?.let { throw it }
        return storedDrafts.values
            .filter { it.type == type }
            .maxByOrNull { it.metadata.updatedAtEpochMillis }
    }

    override suspend fun getDraftByAssociatedRecord(associatedRecordId: String): Draft? {
        failureOnRead?.let { throw it }
        return storedDrafts.values.firstOrNull { it.associatedRecordId == associatedRecordId }
    }

    override suspend fun listDrafts(type: DraftType?): List<Draft> {
        failureOnRead?.let { throw it }
        return if (type == null) {
            storedDrafts.values.toList()
        } else {
            storedDrafts.values.filter { it.type == type }
        }
    }

    override suspend fun deleteDraft(id: DraftId) {
        failureOnWrite?.let { throw it }
        storedDrafts.remove(id)
    }

    override suspend fun deleteDraftsByType(type: DraftType) {
        failureOnWrite?.let { throw it }
        storedDrafts.entries.removeAll { it.value.type == type }
    }

    override suspend fun deleteStaleDrafts(olderThanEpochMillis: Long): Int {
        failureOnWrite?.let { throw it }
        val toRemove = storedDrafts.filter { it.value.metadata.updatedAtEpochMillis < olderThanEpochMillis }.keys
        toRemove.forEach { storedDrafts.remove(it) }
        return toRemove.size
    }
}

class FakeProjectRepository : ProjectRepository {
    val storedProjects = mutableListOf<Project>()
    var failureOnWrite: ProjectPersistenceException? = null
    var failureOnRead: ProjectPersistenceException? = null

    override suspend fun createProject(project: Project) {
        failureOnWrite?.let { throw it }
        if (storedProjects.any { it.id == project.id }) {
            throw ProjectPersistenceException("Project '${project.id.value}' already exists.")
        }
        storedProjects.add(project)
    }

    override suspend fun getProjectsByTeam(teamId: TeamId, status: ProjectStatus): List<Project> {
        failureOnRead?.let { throw it }
        return storedProjects
            .filter { it.teamId == teamId && it.status == status }
            .sortedByDescending { it.createdAtEpochMillis }
    }

    override suspend fun getProjectById(teamId: TeamId, projectId: ProjectId): Project? {
        failureOnRead?.let { throw it }
        return storedProjects.firstOrNull { it.teamId == teamId && it.id == projectId }
    }

    override suspend fun updateProject(project: Project) {
        failureOnWrite?.let { throw it }
        val index = storedProjects.indexOfFirst { it.id == project.id && it.teamId == project.teamId }
        if (index != -1) {
            storedProjects[index] = project
        } else {
            throw ProjectPersistenceException("Cannot update project '${project.id.value}' under team '${project.teamId.value}': not found.")
        }
    }
}

class FakeIdGenerator(
    private val nextTeamId: String = "team-001",
    private val nextDraftId: String = "draft-001",
    private val nextProjectId: String = "project-001",
) : IdGenerator {
    override fun newTeamId(): TeamId = TeamId(nextTeamId)
    override fun newDraftId(): DraftId = DraftId(nextDraftId)
    override fun newProjectId(): ProjectId = ProjectId(nextProjectId)
}

class FakeTimeProvider(var fixedMillis: Long = 1_700_000_000_000L) : TimeProvider {
    override fun nowEpochMillis(): Long = fixedMillis
}
