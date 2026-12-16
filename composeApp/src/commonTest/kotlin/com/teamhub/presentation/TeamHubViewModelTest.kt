package com.teamhub.presentation

import com.teamhub.application.CompareDraftUseCase
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.DiscardDraftUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.application.GetDraftUseCase
import com.teamhub.application.PurgeStaleDraftsUseCase
import com.teamhub.application.RestoreSessionUseCase
import com.teamhub.application.SaveDraftUseCase
import com.teamhub.application.SaveSessionUseCase
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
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

@OptIn(ExperimentalCoroutinesApi::class)
class TeamHubViewModelTest {

    private val teamRepository = FakeTeamRepository()
    private val sessionRepository = FakeSessionRepository()
    private val draftRepository = FakeDraftRepository()
    private val idGen = FakeIdGenerator("team-mvi-1")
    private val timeProvider = FakeTimeProvider(1_700_000_123L)

    private val createTeamUseCase = CreateTeamUseCase(teamRepository, idGen, timeProvider)
    private val getCurrentTeamUseCase = GetCurrentTeamUseCase(teamRepository)
    private val saveSessionUseCase = SaveSessionUseCase(sessionRepository, timeProvider)
    private val restoreSessionUseCase = RestoreSessionUseCase(sessionRepository, teamRepository)
    private val saveDraftUseCase = SaveDraftUseCase(draftRepository, idGen, timeProvider)
    private val getDraftUseCase = GetDraftUseCase(draftRepository)
    private val discardDraftUseCase = DiscardDraftUseCase(draftRepository)
    private val compareDraftUseCase = CompareDraftUseCase(teamRepository)
    private val purgeStaleDraftsUseCase = PurgeStaleDraftsUseCase(draftRepository, timeProvider)

    private fun createViewModel(testScope: TestScope): TeamHubViewModel {
        return TeamHubViewModel(
            createTeamUseCase = createTeamUseCase,
            getCurrentTeamUseCase = getCurrentTeamUseCase,
            saveSessionUseCase = saveSessionUseCase,
            restoreSessionUseCase = restoreSessionUseCase,
            saveDraftUseCase = saveDraftUseCase,
            getDraftUseCase = getDraftUseCase,
            discardDraftUseCase = discardDraftUseCase,
            compareDraftUseCase = compareDraftUseCase,
            purgeStaleDraftsUseCase = purgeStaleDraftsUseCase,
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
    }

    @Test
    fun fallbackToWelcomeWhenSessionPointsToWorkspaceButTeamWasDeleted() = runTest {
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

        // Advance debounce to trigger autosave draft
        testDispatcher.scheduler.advanceTimeBy(1_000L)

        vm.submitCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Alpha Builders", workspaceState.team.name.value)
        assertEquals("Building lasting systems.", workspaceState.team.description?.value)
        assertEquals(1, teamRepository.storedTeams.size)

        // Draft should be cleaned up
        val remainingDrafts = draftRepository.listDrafts()
        assertEquals(0, remainingDrafts.size)

        // Session should be saved with workspace destination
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

        // Advance past 800ms debounce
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
}

