package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.ProjectDescription
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.ProjectPersistenceException
import com.teamhub.testing.FakeIdGenerator
import com.teamhub.testing.FakeProjectRepository
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTeamRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CreateProjectUseCaseTest {
    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val projectRepository = FakeProjectRepository()
    private val idGenerator = FakeIdGenerator(nextProjectId = "project-001")
    private val timeProvider = FakeTimeProvider(1_700_000_005_000L)

    private val activeTeamId = TeamId("team-001")

    private val useCase = CreateProjectUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        projectRepository = projectRepository,
        idGenerator = idGenerator,
        timeProvider = timeProvider,
    )

    @BeforeTest
    fun setUp() = runTest {
        teamRepository.createTeam(
            Team(
                id = activeTeamId,
                name = TeamName.from("Alpha Builders")!!,
                description = TeamDescription.fromNullable("Engineering organization"),
                createdAtEpochMillis = 1_700_000_000_000L,
            )
        )
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = activeTeamId,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_700_000_001_000L,
            )
        )
    }

    @Test
    fun createsProjectWithActiveTeamContextAndTimestamps() = runTest {
        val result = useCase.execute(
            rawName = "Quantum Engine",
            rawDescription = "High performance simulation kernel",
        )

        val success = assertIs<CreateProjectResult.Success>(result)
        assertEquals("project-001", success.project.id.value)
        assertEquals(activeTeamId, success.project.teamId)
        assertEquals("Quantum Engine", success.project.name.value)
        assertEquals("High performance simulation kernel", success.project.description?.value)
        assertEquals(1_700_000_005_000L, success.project.createdAtEpochMillis)
        assertEquals(1_700_000_005_000L, success.project.updatedAtEpochMillis)
        assertEquals(ProjectStatus.ACTIVE, success.project.status)

        assertEquals(1, projectRepository.storedProjects.size)
        assertEquals(success.project, projectRepository.storedProjects.single())
    }

    @Test
    fun createsProjectWithBlankDescriptionNormalizedToNull() = runTest {
        val result = useCase.execute(
            rawName = "Quantum Engine",
            rawDescription = "   ",
        )

        val success = assertIs<CreateProjectResult.Success>(result)
        assertNull(success.project.description)
    }

    @Test
    fun rejectsBlankNameAndPersistsNothing() = runTest {
        val result = useCase.execute("   ")

        val error = assertIs<CreateProjectResult.ValidationError>(result)
        assertEquals(ProjectValidationError.BLANK_PROJECT_NAME, error.error)
        assertTrue(projectRepository.storedProjects.isEmpty())
    }

    @Test
    fun rejectsNameExceedingMaximumLength() = runTest {
        val result = useCase.execute("A".repeat(51))

        val error = assertIs<CreateProjectResult.ValidationError>(result)
        assertEquals(ProjectValidationError.PROJECT_NAME_TOO_LONG, error.error)
        assertTrue(projectRepository.storedProjects.isEmpty())
    }

    @Test
    fun rejectsDescriptionExceedingMaximumLength() = runTest {
        val result = useCase.execute("Valid Name", "D".repeat(501))

        val error = assertIs<CreateProjectResult.ValidationError>(result)
        assertEquals(ProjectValidationError.PROJECT_DESCRIPTION_TOO_LONG, error.error)
        assertTrue(projectRepository.storedProjects.isEmpty())
    }

    @Test
    fun failsWhenSessionIsAbsent() = runTest {
        sessionRepository.clearSession()

        val result = useCase.execute("Quantum Engine")

        assertIs<CreateProjectResult.NoActiveTeam>(result)
        assertTrue(projectRepository.storedProjects.isEmpty())
    }

    @Test
    fun failsWhenActiveTeamIdIsNullInSession() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = null,
                lastDestination = NavigationDestination.WELCOME,
                updatedAtEpochMillis = 1_700_000_001_000L,
            )
        )

        val result = useCase.execute("Quantum Engine")

        assertIs<CreateProjectResult.NoActiveTeam>(result)
        assertTrue(projectRepository.storedProjects.isEmpty())
    }

    @Test
    fun failsWhenActiveTeamDoesNotExistInTeamRepository() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = TeamId("non-existent"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_700_000_001_000L,
            )
        )

        val result = useCase.execute("Quantum Engine")

        assertIs<CreateProjectResult.ActiveTeamNotFound>(result)
        assertTrue(projectRepository.storedProjects.isEmpty())
    }

    @Test
    fun returnsPersistenceErrorWhenProjectRepositoryFails() = runTest {
        projectRepository.failureOnWrite = ProjectPersistenceException("Disk failure")

        val result = useCase.execute("Quantum Engine")

        val error = assertIs<CreateProjectResult.PersistenceError>(result)
        assertEquals("Disk failure", error.cause)
    }
}
