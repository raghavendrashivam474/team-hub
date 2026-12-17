package com.teamhub.presentation

import com.teamhub.application.CompareDraftUseCase
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.DiscardDraftUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.application.GetDraftUseCase
import com.teamhub.application.GetTeamByIdUseCase
import com.teamhub.application.ListTeamsUseCase
import com.teamhub.application.PurgeStaleDraftsUseCase
import com.teamhub.application.RestoreSessionUseCase
import com.teamhub.application.SaveDraftUseCase
import com.teamhub.application.SaveSessionUseCase
import com.teamhub.application.SwitchActiveTeamUseCase
import com.teamhub.application.UpdateTeamUseCase
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamDraftPayload
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.testing.FakeDraftRepository
import com.teamhub.testing.FakeIdGenerator
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTeamRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.teamhub.application.ArchiveProjectUseCase
import com.teamhub.application.CreateProjectUseCase
import com.teamhub.application.GetProjectByIdUseCase
import com.teamhub.application.ListProjectsUseCase
import com.teamhub.application.RestoreProjectUseCase
import com.teamhub.application.UpdateProjectUseCase
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectName
import com.teamhub.domain.ProjectStatus
import com.teamhub.presentation.WorkspaceRoute
import com.teamhub.testing.FakeProjectRepository

@OptIn(ExperimentalCoroutinesApi::class)
class TeamHubViewModelTest {

    private val teamRepository = FakeTeamRepository()
    private val sessionRepository = FakeSessionRepository()
    private val draftRepository = FakeDraftRepository()
    private val idGen = FakeIdGenerator("team-mvi-1")
    private val timeProvider = FakeTimeProvider(1_700_000_123L)

    private val createTeamUseCase = CreateTeamUseCase(teamRepository, idGen, timeProvider)
    private val getCurrentTeamUseCase = GetCurrentTeamUseCase(teamRepository)
    private val listTeamsUseCase = ListTeamsUseCase(teamRepository)
    private val getTeamByIdUseCase = GetTeamByIdUseCase(teamRepository)
    private val updateTeamUseCase = UpdateTeamUseCase(teamRepository)
    private val switchActiveTeamUseCase = SwitchActiveTeamUseCase(teamRepository, sessionRepository, timeProvider)
    private val saveSessionUseCase = SaveSessionUseCase(sessionRepository, timeProvider)
    private val restoreSessionUseCase = RestoreSessionUseCase(sessionRepository, teamRepository)
    private val saveDraftUseCase = SaveDraftUseCase(draftRepository, idGen, timeProvider)
    private val getDraftUseCase = GetDraftUseCase(draftRepository)
    private val discardDraftUseCase = DiscardDraftUseCase(draftRepository)
    private val compareDraftUseCase = CompareDraftUseCase(teamRepository)
    private val purgeStaleDraftsUseCase = PurgeStaleDraftsUseCase(draftRepository, timeProvider)
    private val projectRepository = FakeProjectRepository()
    private val createProjectUseCase = CreateProjectUseCase(sessionRepository, teamRepository, projectRepository, idGen, timeProvider)
    private val listProjectsUseCase = ListProjectsUseCase(sessionRepository, teamRepository, projectRepository)
    private val getProjectByIdUseCase = GetProjectByIdUseCase(sessionRepository, teamRepository, projectRepository)
    private val updateProjectUseCase = UpdateProjectUseCase(sessionRepository, teamRepository, projectRepository, timeProvider)
    private val archiveProjectUseCase = ArchiveProjectUseCase(sessionRepository, teamRepository, projectRepository, timeProvider)
    private val restoreProjectUseCase = RestoreProjectUseCase(sessionRepository, teamRepository, projectRepository, timeProvider)

    private fun createViewModel(testScope: TestScope): TeamHubViewModel {
        return TeamHubViewModel(
            createTeamUseCase = createTeamUseCase,
            getCurrentTeamUseCase = getCurrentTeamUseCase,
            listTeamsUseCase = listTeamsUseCase,
            getTeamByIdUseCase = getTeamByIdUseCase,
            updateTeamUseCase = updateTeamUseCase,
            switchActiveTeamUseCase = switchActiveTeamUseCase,
            saveSessionUseCase = saveSessionUseCase,
            restoreSessionUseCase = restoreSessionUseCase,
            saveDraftUseCase = saveDraftUseCase,
            getDraftUseCase = getDraftUseCase,
            discardDraftUseCase = discardDraftUseCase,
            compareDraftUseCase = compareDraftUseCase,
            purgeStaleDraftsUseCase = purgeStaleDraftsUseCase,
            createProjectUseCase = createProjectUseCase,
            listProjectsUseCase = listProjectsUseCase,
            getProjectByIdUseCase = getProjectByIdUseCase,
            updateProjectUseCase = updateProjectUseCase,
            archiveProjectUseCase = archiveProjectUseCase,
            restoreProjectUseCase = restoreProjectUseCase,
            scope = testScope,
            autosaveDebounceMillis = 800L,
            autosavePeriodicMillis = 0L,
        )
    }

    @Test
    fun startsInLoadingAndTransitionsToWelcomeWhenNoTeamAndNoSessionExists() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)

        assertEquals(TeamHubState.Loading, vm.state.value)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(TeamHubState.Welcome, vm.state.value)
    }

    @Test
    fun startsInLoadingAndRestoresWorkspaceWhenSessionPointsToWorkspaceWithValidTeam() = runTest {
        val existingTeam = Team(
            id = TeamId("team-existing"),
            name = TeamName.from("Existing Crew")!!,
            description = null,
            createdAtEpochMillis = 1_700_000_000L,
        )
        teamRepository.storedTeams.add(existingTeam)
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = existingTeam.id,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_700_000_100L,
            )
        )

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)

        testDispatcher.scheduler.advanceUntilIdle()
        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Existing Crew", workspaceState.team.name.value)
        assertEquals(1, workspaceState.availableTeams.size)
    }

    @Test
    fun fallbackToWelcomeWhenSessionPointsToWorkspaceButTeamWasDeletedAndNoOtherTeamsExist() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = TeamId("non-existent-team"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_700_000_100L,
            )
        )

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)

        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(TeamHubState.Welcome, vm.state.value)
    }

    @Test
    fun switchingActiveTeamUpdatesActiveWorkspaceAndSavesSession() = runTest {
        val teamA = Team(
            id = TeamId("team-a"),
            name = TeamName.from("Team Alpha")!!,
            description = null,
            createdAtEpochMillis = 1_000L,
        )
        val teamB = Team(
            id = TeamId("team-b"),
            name = TeamName.from("Team Beta")!!,
            description = null,
            createdAtEpochMillis = 2_000L,
        )
        teamRepository.storedTeams.addAll(listOf(teamA, teamB))

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        // Select Team B
        vm.selectTeam(teamB.id)
        testDispatcher.scheduler.advanceUntilIdle()

        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Team Beta", workspaceState.team.name.value)
        assertEquals(2, workspaceState.availableTeams.size)

        val savedSession = sessionRepository.getSession()
        assertNotNull(savedSession)
        assertEquals(teamB.id, savedSession.activeTeamId)
        assertEquals(NavigationDestination.WORKSPACE, savedSession.lastDestination)
    }

    @Test
    fun openingTeamSelectionShowsAllAvailableTeams() = runTest {
        val teamA = Team(
            id = TeamId("team-a"),
            name = TeamName.from("Team Alpha")!!,
            description = null,
            createdAtEpochMillis = 1_000L,
        )
        val teamB = Team(
            id = TeamId("team-b"),
            name = TeamName.from("Team Beta")!!,
            description = null,
            createdAtEpochMillis = 2_000L,
        )
        teamRepository.storedTeams.addAll(listOf(teamA, teamB))

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openTeamSelection()
        testDispatcher.scheduler.advanceUntilIdle()

        val selectionState = assertIs<TeamHubState.TeamSelection>(vm.state.value)
        assertEquals(2, selectionState.teams.size)
    }

    @Test
    fun editingTeamIdentityUpdatesPersistedRecordAndReflectsInWorkspace() = runTest {
        val teamA = Team(
            id = TeamId("team-a"),
            name = TeamName.from("Original Name")!!,
            description = TeamDescription.fromNullable("Original Desc"),
            createdAtEpochMillis = 1_000L,
        )
        teamRepository.storedTeams.add(teamA)

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.selectTeam(teamA.id)
        testDispatcher.scheduler.advanceUntilIdle()

        // Start editing
        vm.startEditingTeam(teamA)
        vm.onEditNameChanged("Renamed Alpha")
        vm.onEditDescriptionChanged("Updated description")
        vm.submitEditTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Renamed Alpha", workspaceState.team.name.value)
        assertEquals("Updated description", workspaceState.team.description?.value)
        assertEquals(teamA.id, workspaceState.team.id)
        assertEquals(1_000L, workspaceState.team.createdAtEpochMillis)
    }

    @Test
    fun restoresCreateTeamDestinationFromSessionWhenNoTeamExists() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = null,
                lastDestination = NavigationDestination.CREATE_TEAM,
                updatedAtEpochMillis = 1_700_000_100L,
            )
        )

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)

        testDispatcher.scheduler.advanceUntilIdle()
        assertIs<TeamHubState.CreateTeam>(vm.state.value)
    }

    @Test
    fun submittingBlankNameShowsValidationErrorWithoutCallingPersistence() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onNameChanged("   ")
        vm.submitCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        val createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertEquals("Team name cannot be blank.", createTeamState.validationError)
        assertEquals(0, teamRepository.storedTeams.size)
    }

    @Test
    fun successfulSubmissionCleansUpDraftAndTransitionsToWorkspaceState() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onNameChanged("Alpha Builders")
        vm.onDescriptionChanged("Building lasting systems.")

        testDispatcher.scheduler.advanceTimeBy(1_000L)

        vm.submitCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Alpha Builders", workspaceState.team.name.value)
        assertEquals("Building lasting systems.", workspaceState.team.description?.value)
        assertEquals(1, teamRepository.storedTeams.size)

        val remainingDrafts = draftRepository.listDrafts()
        assertEquals(0, remainingDrafts.size)

        val savedSession = sessionRepository.getSession()
        assertNotNull(savedSession)
        assertEquals(NavigationDestination.WORKSPACE, savedSession.lastDestination)
    }

    @Test
    fun autosaveIsTriggeredWhenEditingDraftAndUpdatesSaveStatus() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onNameChanged("In-Progress Name")
        testDispatcher.scheduler.runCurrent()

        var createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertEquals(SaveStatus.UnsavedChanges, createTeamState.saveStatus)

        testDispatcher.scheduler.advanceTimeBy(900L)
        testDispatcher.scheduler.runCurrent()

        createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertEquals(SaveStatus.Saved(1_700_000_123L), createTeamState.saveStatus)

        val drafts = draftRepository.listDrafts()
        assertEquals(1, drafts.size)
        val payload = TeamDraftPayload.fromJson(drafts.first().payloadJson)
        assertEquals("In-Progress Name", payload.name)
    }

    @Test
    fun detectsRecoverableDraftAndDisplaysRecoveryBannerOnCreateTeam() = runTest {
        val existingDraft = Draft(
            id = DraftId("draft-rec-1"),
            type = DraftType.TEAM_CREATION,
            associatedRecordId = null,
            payloadJson = TeamDraftPayload(name = "Recovered Team", description = "Draft desc").toJson(),
            metadata = DraftMetadata(
                createdAtEpochMillis = 1_699_000_000L,
                updatedAtEpochMillis = 1_699_000_500L,
                status = DraftStatus.SAVED,
            ),
        )
        draftRepository.saveDraft(existingDraft)

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        val createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertTrue(createTeamState.showRecoveryBanner)
        assertNotNull(createTeamState.recoveredDraft)
        val payload = TeamDraftPayload.fromJson(createTeamState.recoveredDraft?.payloadJson)
        assertEquals("Recovered Team", payload.name)
    }

    @Test
    fun acceptingDraftRecoveryHidesBannerAndRetainsFormFields() = runTest {
        val existingDraft = Draft(
            id = DraftId("draft-rec-2"),
            type = DraftType.TEAM_CREATION,
            associatedRecordId = null,
            payloadJson = TeamDraftPayload(name = "Recovered Alpha", description = "Recovered desc").toJson(),
            metadata = DraftMetadata(
                createdAtEpochMillis = 1_699_000_000L,
                updatedAtEpochMillis = 1_699_000_500L,
                status = DraftStatus.SAVED,
            ),
        )
        draftRepository.saveDraft(existingDraft)

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.acceptRecoveredDraft()

        val createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertEquals("Recovered Alpha", createTeamState.nameInput)
        assertEquals("Recovered desc", createTeamState.descriptionInput)
        assertEquals(false, createTeamState.showRecoveryBanner)
    }

    @Test
    fun discardingDraftRecoveryClearsBannerAndDeletesDraft() = runTest {
        val existingDraft = Draft(
            id = DraftId("draft-rec-3"),
            type = DraftType.TEAM_CREATION,
            associatedRecordId = null,
            payloadJson = TeamDraftPayload(name = "Discard Me", description = "").toJson(),
            metadata = DraftMetadata(
                createdAtEpochMillis = 1_699_000_000L,
                updatedAtEpochMillis = 1_699_000_500L,
                status = DraftStatus.SAVED,
            ),
        )
        draftRepository.saveDraft(existingDraft)

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.discardRecoveredDraft()
        testDispatcher.scheduler.advanceUntilIdle()

        val createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertEquals(false, createTeamState.showRecoveryBanner)
        assertNull(createTeamState.recoveredDraft)
        assertEquals(0, draftRepository.listDrafts().size)
    }

    @Test
    fun inspectingDraftDifferencesGeneratesComparisonAndOpensDiffDialog() = runTest {
        val existingDraft = Draft(
            id = DraftId("draft-rec-4"),
            type = DraftType.TEAM_CREATION,
            associatedRecordId = null,
            payloadJson = TeamDraftPayload(name = "Diff Team", description = "Draft Description").toJson(),
            metadata = DraftMetadata(
                createdAtEpochMillis = 1_699_000_000L,
                updatedAtEpochMillis = 1_699_000_500L,
                status = DraftStatus.SAVED,
            ),
        )
        draftRepository.saveDraft(existingDraft)

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.inspectDraftDifferences()
        testDispatcher.scheduler.advanceUntilIdle()

        val createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertNotNull(createTeamState.inspectionComparison)
        assertEquals(2, createTeamState.inspectionComparison?.differences?.size)

        vm.dismissInspectionDialog()
        val closedState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertNull(closedState.inspectionComparison)
    }

    @Test
    fun projectLifecycleInWorkspaceWorksCorrectly() = runTest {
        val existingTeam = Team(
            id = TeamId("team-proj-1"),
            name = TeamName.from("Project Lab")!!,
            description = null,
            createdAtEpochMillis = 1_700_000_000L,
        )
        teamRepository.storedTeams.add(existingTeam)
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = existingTeam.id,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_700_000_100L,
            )
        )

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val vm = createViewModel(scope)
        testDispatcher.scheduler.advanceUntilIdle()

        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals(WorkspaceRoute.Home, workspaceState.workspaceRoute)
        assertTrue(workspaceState.projects.isEmpty())

        // 1. Open Directory
        vm.openProjectDirectory()
        testDispatcher.scheduler.advanceUntilIdle()
        val dirState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals(WorkspaceRoute.ProjectDirectory, dirState.workspaceRoute)

        // 2. Open Create Dialog and Submit
        vm.openCreateProjectDialog()
        vm.onCreateProjectNameChanged("Alpha Initiative")
        vm.onCreateProjectDescriptionChanged("Initial project description")
        vm.submitCreateProject()
        testDispatcher.scheduler.advanceUntilIdle()

        val overviewState = assertIs<TeamHubState.Workspace>(vm.state.value)
        val projectId = overviewState.selectedProject?.id
        assertNotNull(projectId)
        assertEquals("Alpha Initiative", overviewState.selectedProject?.name?.value)
        assertEquals(WorkspaceRoute.ProjectOverview(projectId), overviewState.workspaceRoute)

        // 3. Edit Project
        vm.openProjectEdit(projectId)
        val editState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals(WorkspaceRoute.ProjectEdit(projectId), editState.workspaceRoute)
        vm.onEditProjectNameChanged("Alpha Initiative Revised")
        vm.submitEditProject(projectId)
        testDispatcher.scheduler.advanceUntilIdle()

        val revisedState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Alpha Initiative Revised", revisedState.selectedProject?.name?.value)

        // 4. Archive Project
        vm.archiveProject(projectId)
        testDispatcher.scheduler.advanceUntilIdle()
        val archivedState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals(ProjectStatus.ARCHIVED, archivedState.selectedProject?.status)

        // 5. Restore Project
        vm.restoreProject(projectId)
        testDispatcher.scheduler.advanceUntilIdle()
        val restoredState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals(ProjectStatus.ACTIVE, restoredState.selectedProject?.status)
    }
}
