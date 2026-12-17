package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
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

class GetProjectByIdUseCaseTest {
    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val projectRepository = FakeProjectRepository()

    private val teamAlpha = TeamId("team-alpha")
    private val teamBeta = TeamId("team-beta")

    private val useCase = GetProjectByIdUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        projectRepository = projectRepository,
    )

    private val alphaActiveProject = Project(
        id = ProjectId("proj-a1"),
        teamId = teamAlpha,
        name = ProjectName.from("Alpha Active")!!,
        description = ProjectDescription.fromNullable("Active description"),
        createdAtEpochMillis = 10000L,
        updatedAtEpochMillis = 10000L,
        status = ProjectStatus.ACTIVE,
    )

    private val alphaArchivedProject = Project(
        id = ProjectId("proj-a2"),
        teamId = teamAlpha,
        name = ProjectName.from("Alpha Archived")!!,
        description = null,
        createdAtEpochMillis = 11000L,
        updatedAtEpochMillis = 12000L,
        status = ProjectStatus.ARCHIVED,
    )

    private val betaProject = Project(
        id = ProjectId("proj-b1"),
        teamId = teamBeta,
        name = ProjectName.from("Beta Secret")!!,
        description = null,
        createdAtEpochMillis = 13000L,
        updatedAtEpochMillis = 13000L,
        status = ProjectStatus.ACTIVE,
    )

    @BeforeTest
    fun setUp() = runTest {
        teamRepository.createTeam(
            Team(id = teamAlpha, name = TeamName.from("Alpha")!!, description = null, createdAtEpochMillis = 1000L)
        )
        teamRepository.createTeam(
            Team(id = teamBeta, name = TeamName.from("Beta")!!, description = null, createdAtEpochMillis = 2000L)
        )
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = teamAlpha,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 3000L,
            )
        )
        projectRepository.createProject(alphaActiveProject)
        projectRepository.createProject(alphaArchivedProject)
        projectRepository.createProject(betaProject)
    }

    @Test
    fun returnsActiveProjectOwnedByActiveTeam() = runTest {
        val result = useCase.execute(alphaActiveProject.id)

        val success = assertIs<GetProjectByIdResult.Success>(result)
        assertEquals(alphaActiveProject, success.project)
    }

    @Test
    fun returnsArchivedProjectOwnedByActiveTeam() = runTest {
        val result = useCase.execute(alphaArchivedProject.id)

        val success = assertIs<GetProjectByIdResult.Success>(result)
        assertEquals(alphaArchivedProject, success.project)
    }

    @Test
    fun returnsNotFoundWhenProjectDoesNotExist() = runTest {
        val result = useCase.execute(ProjectId("proj-missing"))

        assertIs<GetProjectByIdResult.NotFound>(result)
    }

    @Test
    fun returnsUniformNotFoundForProjectOwnedByAnotherTeam() = runTest {
        val crossTeamResult = useCase.execute(betaProject.id)
        val missingResult = useCase.execute(ProjectId("proj-missing"))

        assertIs<GetProjectByIdResult.NotFound>(crossTeamResult)
        assertEquals(missingResult, crossTeamResult)
    }

    @Test
    fun failsWhenSessionIsAbsent() = runTest {
        sessionRepository.clearSession()

        val result = useCase.execute(alphaActiveProject.id)

        assertIs<GetProjectByIdResult.NoActiveTeam>(result)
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

        val result = useCase.execute(alphaActiveProject.id)

        assertIs<GetProjectByIdResult.NoActiveTeam>(result)
    }

    @Test
    fun failsWhenActiveTeamDoesNotExistInRepository() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = TeamId("team-ghost"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 4000L,
            )
        )

        val result = useCase.execute(alphaActiveProject.id)

        assertIs<GetProjectByIdResult.ActiveTeamNotFound>(result)
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        projectRepository.failureOnRead = ProjectPersistenceException("Read failure")

        val result = useCase.execute(alphaActiveProject.id)

        val error = assertIs<GetProjectByIdResult.PersistenceError>(result)
        assertEquals("Read failure", error.cause)
    }
}
