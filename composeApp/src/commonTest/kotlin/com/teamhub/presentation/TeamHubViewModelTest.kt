package com.teamhub.presentation

import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.testing.FakeIdGenerator
import com.teamhub.testing.FakeTeamRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class TeamHubViewModelTest {

    private val repository = FakeTeamRepository()
    private val idGen = FakeIdGenerator("team-mvi-1")
    private val timeProvider = FakeTimeProvider(1_700_000_123L)
    private val createUseCase = CreateTeamUseCase(repository, idGen, timeProvider)
    private val getUseCase = GetCurrentTeamUseCase(repository)

    @Test
    fun startsInLoadingAndTransitionsToWelcomeWhenNoTeamExists() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)

        val vm = TeamHubViewModel(createUseCase, getUseCase, scope)
        assertEquals(TeamHubState.Loading, vm.state.value)

        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(TeamHubState.Welcome, vm.state.value)
    }

    @Test
    fun startsInLoadingAndRestoresWorkspaceWhenTeamExists() = runTest {
        val existingTeam = Team(
            id = TeamId("team-existing"),
            name = TeamName.from("Existing Crew")!!,
            description = null,
            createdAtEpochMillis = 1_700_000_000L,
        )
        repository.storedTeams.add(existingTeam)

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)

        val vm = TeamHubViewModel(createUseCase, getUseCase, scope)
        testDispatcher.scheduler.advanceUntilIdle()

        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Existing Crew", workspaceState.team.name.value)
    }

    @Test
    fun submittingBlankNameShowsValidationErrorWithoutCallingPersistence() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)

        val vm = TeamHubViewModel(createUseCase, getUseCase, scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        vm.onNameChanged("   ")
        vm.submitCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        val createTeamState = assertIs<TeamHubState.CreateTeam>(vm.state.value)
        assertEquals("Team name cannot be blank.", createTeamState.validationError)
        assertEquals(0, repository.storedTeams.size)
    }

    @Test
    fun successfulSubmissionTransitionsToWorkspaceState() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)

        val vm = TeamHubViewModel(createUseCase, getUseCase, scope)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.openCreateTeam()
        vm.onNameChanged("Alpha Builders")
        vm.onDescriptionChanged("Building lasting systems.")
        vm.submitCreateTeam()
        testDispatcher.scheduler.advanceUntilIdle()

        val workspaceState = assertIs<TeamHubState.Workspace>(vm.state.value)
        assertEquals("Alpha Builders", workspaceState.team.name.value)
        assertEquals("Building lasting systems.", workspaceState.team.description?.value)
        assertEquals(1, repository.storedTeams.size)
    }
}