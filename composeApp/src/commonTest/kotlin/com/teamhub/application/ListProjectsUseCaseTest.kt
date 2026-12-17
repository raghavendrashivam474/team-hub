package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.testing.FakeProjectRepository
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTeamRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ListProjectsUseCaseTest {
    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val projectRepository = FakeProjectRepository()

    private val teamAlpha = TeamId("team-alpha")
    private val teamBeta = TeamId("team-beta")

    private val useCase = ListProjectsUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        projectRepository = projectRepository,
    )

    @BeforeTest
    fun setUp() = runTest {
        teamRepository.createTeam(
            Team(
                id = teamAlpha,
                name = TeamName.from("Alpha Corp")!!,
                description = TeamDescription.fromNullable("Alpha workspace"),
                createdAtEpochMillis = 1000L,
            )
        )
        teamRepository.createTeam(
            Team(
                id = teamBeta,
                name = TeamName.from("Beta Corp")!!,
                description = TeamDescription.fromNullable("Beta workspace"),
                createdAtEpochMillis = 2000L,
            )
        )

        // Set active session to Alpha
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = teamAlpha,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 3000L,
            )
        )

        // Populate projects across teams and statuses
        projectRepository.createProject(
            Project(
                id = ProjectId("proj-a1"),
                teamId = teamAlpha,
                name = ProjectName.from("Alpha Active 1")!!,
                description = null,
                createdAtEpochMillis = 10000L,
                updatedAtEpochMillis = 10000L,
                status = ProjectStatus.ACTIVE,
            )
        )
        projectRepository.createProject(
            Project(
                id = ProjectId("proj-a2"),
                teamId = teamAlpha,
                name = ProjectName.from("Alpha Active 2")!!,
                description = null,
                createdAtEpochMillis = 20000L,
                updatedAtEpochMillis = 20000L,
                status = ProjectStatus.ACTIVE,
            )
        )
        projectRepository.createProject(
            Project(
                id = ProjectId("proj-a3"),
                teamId = teamAlpha,
                name = ProjectName.from("Alpha Archived")!!,
                description = null,
                createdAtEpochMillis = 15000L,
                updatedAtEpochMillis = 25000L,
                status = ProjectStatus.ARCHIVED,
            )
        )
        projectRepository.createProject(
            Project(
                id = ProjectId("proj-b1"),
                teamId = teamBeta,
                name = ProjectName.from("Beta Active")!!,
                description = null,
                createdAtEpochMillis = 12000L,
                updatedAtEpochMillis = 12000L,
                status = ProjectStatus.ACTIVE,
            )
        )
    }

    @Test
    fun returnsOnlyActiveProjectsForActiveTeamOrderedNewestFirst() = runTest {
        val result = useCase.execute(ProjectStatus.ACTIVE)

        val success = assertIs<ListProjectsResult.Success>(result)
        assertEquals(ProjectStatus.ACTIVE, success.status)
        assertEquals(2, success.projects.size)
        // Ordered descending by createdAt
        assertEquals("proj-a2", success.projects[0].id.value)
        assertEquals("proj-a1", success.projects[1].id.value)
    }

    @Test
    fun returnsOnlyArchivedProjectsForActiveTeam() = runTest {
        val result = useCase.execute(ProjectStatus.ARCHIVED)

        val success = assertIs<ListProjectsResult.Success>(result)
        assertEquals(ProjectStatus.ARCHIVED, success.status)
        assertEquals(1, success.projects.size)
        assertEquals("proj-a3", success.projects[0].id.value)
    }

    @Test
    fun returnsEmptyListWhenTeamHasNoMatchingProjects() = runTest {
        // Switch session to Beta
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = teamBeta,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 4000L,
            )
        )

        val result = useCase.execute(ProjectStatus.ARCHIVED)

        val success = assertIs<ListProjectsResult.Success>(result)
        assertTrue(success.projects.isEmpty())
    }

    @Test
    fun failsWhenSessionIsAbsent() = runTest {
        sessionRepository.clearSession()

        val result = useCase.execute()

        assertIs<ListProjectsResult.NoActiveTeam>(result)
    }

    @Test
    fun failsWhenActiveTeamIdIsNull() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = null,
                lastDestination = NavigationDestination.WELCOME,
                updatedAtEpochMillis = 4000L,
            )
        )

        val result = useCase.execute()

        assertIs<ListProjectsResult.NoActiveTeam>(result)
    }

    @Test
    fun failsWhenActiveTeamDoesNotExistInRepository() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = TeamId("non-existent"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 4000L,
            )
        )

        val result = useCase.execute()

        assertIs<ListProjectsResult.ActiveTeamNotFound>(result)
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        projectRepository.failureOnRead = ProjectPersistenceException("Read timeout")

        val result = useCase.execute()

        val error = assertIs<ListProjectsResult.PersistenceError>(result)
        assertEquals("Read timeout", error.cause)
    }
}
