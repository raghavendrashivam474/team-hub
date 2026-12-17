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
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ProjectLifecycleUseCasesTest {
    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val projectRepository = FakeProjectRepository()
    private val timeProvider = FakeTimeProvider(1_700_000_100_000L)

    private val teamAlpha = TeamId("team-alpha")
    private val teamBeta = TeamId("team-beta")

    private val updateUseCase = UpdateProjectUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        projectRepository = projectRepository,
        timeProvider = timeProvider,
    )
    private val archiveUseCase = ArchiveProjectUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        projectRepository = projectRepository,
        timeProvider = timeProvider,
    )
    private val restoreUseCase = RestoreProjectUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        projectRepository = projectRepository,
        timeProvider = timeProvider,
    )

    private val projectAlpha1 = Project(
        id = ProjectId("proj-a1"),
        teamId = teamAlpha,
        name = ProjectName.from("Alpha Active")!!,
        description = ProjectDescription.fromNullable("Original desc"),
        createdAtEpochMillis = 1_700_000_000_000L,
        updatedAtEpochMillis = 1_700_000_000_000L,
        status = ProjectStatus.ACTIVE,
    )

    private val projectAlphaArchived = Project(
        id = ProjectId("proj-a2"),
        teamId = teamAlpha,
        name = ProjectName.from("Alpha Archived")!!,
        description = null,
        createdAtEpochMillis = 1_700_000_000_000L,
        updatedAtEpochMillis = 1_700_000_010_000L,
        status = ProjectStatus.ARCHIVED,
    )

    private val projectBeta1 = Project(
        id = ProjectId("proj-b1"),
        teamId = teamBeta,
        name = ProjectName.from("Beta Active")!!,
        description = null,
        createdAtEpochMillis = 1_700_000_000_000L,
        updatedAtEpochMillis = 1_700_000_000_000L,
        status = ProjectStatus.ACTIVE,
    )

    @BeforeTest
    fun setUp() = runTest {
        teamRepository.createTeam(
            Team(id = teamAlpha, name = TeamName.from("Alpha Team")!!, description = null, createdAtEpochMillis = 1000L)
        )
        teamRepository.createTeam(
            Team(id = teamBeta, name = TeamName.from("Beta Team")!!, description = null, createdAtEpochMillis = 2000L)
        )
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = teamAlpha,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 3000L,
            )
        )
        projectRepository.createProject(projectAlpha1)
        projectRepository.createProject(projectAlphaArchived)
        projectRepository.createProject(projectBeta1)
    }

    // --- UpdateProjectUseCase Tests ---

    @Test
    fun updateProjectModifiesNameAndDescriptionAndRefreshesTimestamp() = runTest {
        timeProvider.fixedMillis = 1_700_000_200_000L

        val result = updateUseCase.execute(
            projectId = projectAlpha1.id,
            rawName = "Updated Alpha Name",
            rawDescription = "Updated Alpha Description",
        )

        val success = assertIs<UpdateProjectResult.Success>(result)
        assertEquals("Updated Alpha Name", success.project.name.value)
        assertEquals("Updated Alpha Description", success.project.description?.value)
        assertEquals(1_700_000_000_000L, success.project.createdAtEpochMillis)
        assertEquals(1_700_000_200_000L, success.project.updatedAtEpochMillis)

        val stored = projectRepository.getProjectById(teamAlpha, projectAlpha1.id)
        assertEquals(success.project, stored)
    }

    @Test
    fun updateProjectClearsDescriptionWhenBlank() = runTest {
        val result = updateUseCase.execute(
            projectId = projectAlpha1.id,
            rawName = "Updated Name",
            rawDescription = "   ",
        )

        val success = assertIs<UpdateProjectResult.Success>(result)
        assertNull(success.project.description)
    }

    @Test
    fun updateProjectRejectsBlankName() = runTest {
        val result = updateUseCase.execute(
            projectId = projectAlpha1.id,
            rawName = "   ",
        )

        val error = assertIs<UpdateProjectResult.ValidationError>(result)
        assertEquals(ProjectValidationError.BLANK_PROJECT_NAME, error.error)
    }

    @Test
    fun updateProjectRejectsNameTooLong() = runTest {
        val result = updateUseCase.execute(
            projectId = projectAlpha1.id,
            rawName = "N".repeat(51),
        )

        val error = assertIs<UpdateProjectResult.ValidationError>(result)
        assertEquals(ProjectValidationError.PROJECT_NAME_TOO_LONG, error.error)
    }

    @Test
    fun updateProjectRejectsDescriptionTooLong() = runTest {
        val result = updateUseCase.execute(
            projectId = projectAlpha1.id,
            rawName = "Valid Name",
            rawDescription = "D".repeat(501),
        )

        val error = assertIs<UpdateProjectResult.ValidationError>(result)
        assertEquals(ProjectValidationError.PROJECT_DESCRIPTION_TOO_LONG, error.error)
    }

    @Test
    fun updateProjectReturnsNotFoundForCrossTeamProject() = runTest {
        val result = updateUseCase.execute(
            projectId = projectBeta1.id,
            rawName = "Attempted Hijack",
        )

        assertIs<UpdateProjectResult.NotFound>(result)
    }

    // --- ArchiveProjectUseCase Tests ---

    @Test
    fun archiveProjectTransitionsActiveToArchived() = runTest {
        timeProvider.fixedMillis = 1_700_000_300_000L

        val result = archiveUseCase.execute(projectAlpha1.id)

        val success = assertIs<ArchiveProjectResult.Success>(result)
        assertEquals(ProjectStatus.ARCHIVED, success.project.status)
        assertEquals(1_700_000_300_000L, success.project.updatedAtEpochMillis)

        val stored = projectRepository.getProjectById(teamAlpha, projectAlpha1.id)
        assertEquals(ProjectStatus.ARCHIVED, stored?.status)
    }

    @Test
    fun archiveProjectReturnsAlreadyArchivedIfAlreadyArchived() = runTest {
        val result = archiveUseCase.execute(projectAlphaArchived.id)

        assertIs<ArchiveProjectResult.AlreadyArchived>(result)
    }

    @Test
    fun archiveProjectReturnsNotFoundForCrossTeamProject() = runTest {
        val result = archiveUseCase.execute(projectBeta1.id)

        assertIs<ArchiveProjectResult.NotFound>(result)
    }

    // --- RestoreProjectUseCase Tests ---

    @Test
    fun restoreProjectTransitionsArchivedToActive() = runTest {
        timeProvider.fixedMillis = 1_700_000_400_000L

        val result = restoreUseCase.execute(projectAlphaArchived.id)

        val success = assertIs<RestoreProjectResult.Success>(result)
        assertEquals(ProjectStatus.ACTIVE, success.project.status)
        assertEquals(1_700_000_400_000L, success.project.updatedAtEpochMillis)

        val stored = projectRepository.getProjectById(teamAlpha, projectAlphaArchived.id)
        assertEquals(ProjectStatus.ACTIVE, stored?.status)
    }

    @Test
    fun restoreProjectReturnsAlreadyActiveIfAlreadyActive() = runTest {
        val result = restoreUseCase.execute(projectAlpha1.id)

        assertIs<RestoreProjectResult.AlreadyActive>(result)
    }

    @Test
    fun restoreProjectReturnsNotFoundForCrossTeamProject() = runTest {
        val result = restoreUseCase.execute(projectBeta1.id)

        assertIs<RestoreProjectResult.NotFound>(result)
    }
}
