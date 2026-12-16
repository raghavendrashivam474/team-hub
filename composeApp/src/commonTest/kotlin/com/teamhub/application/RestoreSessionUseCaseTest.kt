package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTeamRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class RestoreSessionUseCaseTest {

    private val sessionRepo = FakeSessionRepository()
    private val teamRepo = FakeTeamRepository()
    private val useCase = RestoreSessionUseCase(sessionRepo, teamRepo)

    private val sampleTeamA = Team(
        id = TeamId("team-001"),
        name = TeamName.from("Aryntra")!!,
        description = TeamDescription.fromNullable("A smart ecosystem"),
        createdAtEpochMillis = 1_000L,
    )

    private val sampleTeamB = Team(
        id = TeamId("team-002"),
        name = TeamName.from("Vanguard")!!,
        description = TeamDescription.fromNullable("Core platform engineering"),
        createdAtEpochMillis = 2_000L,
    )

    @Test
    fun firstLaunchWithNoTeamAndNoSessionReturnsFirstLaunch() = runTest {
        val result = useCase.execute()
        assertIs<RestoreSessionResult.FirstLaunch>(result)
    }

    @Test
    fun existingTeamWithNoSessionRestoresWorkspace() = runTest {
        teamRepo.createTeam(sampleTeamA)

        val result = useCase.execute()

        val restored = assertIs<RestoreSessionResult.Restored>(result)
        assertEquals(NavigationDestination.WORKSPACE, restored.destination)
        assertEquals(sampleTeamA, restored.team)
    }

    @Test
    fun restoresSavedWorkspaceSessionWhenTeamMatches() = runTest {
        teamRepo.createTeam(sampleTeamA)
        teamRepo.createTeam(sampleTeamB)
        sessionRepo.saveSession(
            SessionState(
                activeTeamId = sampleTeamB.id,
                lastDestination = NavigationDestination.WORKSPACE,
                screenContextJson = """{"view":"overview"}""",
                updatedAtEpochMillis = 2_000L,
            )
        )

        val result = useCase.execute()

        val restored = assertIs<RestoreSessionResult.Restored>(result)
        assertEquals(NavigationDestination.WORKSPACE, restored.destination)
        assertEquals(sampleTeamB, restored.team)
        assertEquals("""{"view":"overview"}""", restored.screenContextJson)
    }

    @Test
    fun fallsBackToWelcomeWhenSessionPointsToWorkspaceWithNoTeam() = runTest {
        sessionRepo.saveSession(
            SessionState(
                activeTeamId = TeamId("team-deleted"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 2_000L,
            )
        )

        val result = useCase.execute()

        val fallback = assertIs<RestoreSessionResult.Fallback>(result)
        assertEquals(NavigationDestination.WELCOME, fallback.destination)
        assertNull(fallback.team)
    }

    @Test
    fun fallsBackToTeamSelectionWhenSavedActiveTeamWasDeletedButOtherTeamsExist() = runTest {
        teamRepo.createTeam(sampleTeamA)
        sessionRepo.saveSession(
            SessionState(
                activeTeamId = TeamId("team-missing"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 2_000L,
            )
        )

        val result = useCase.execute()

        val fallback = assertIs<RestoreSessionResult.Fallback>(result)
        assertEquals(NavigationDestination.TEAM_SELECTION, fallback.destination)
    }

    @Test
    fun restoresCreateTeamScreenSession() = runTest {
        sessionRepo.saveSession(
            SessionState(
                activeTeamId = null,
                lastDestination = NavigationDestination.CREATE_TEAM,
                updatedAtEpochMillis = 2_000L,
            )
        )

        val result = useCase.execute()

        val restored = assertIs<RestoreSessionResult.Restored>(result)
        assertEquals(NavigationDestination.CREATE_TEAM, restored.destination)
    }

    @Test
    fun restoresTeamSelectionDestinationWhenTeamsExist() = runTest {
        teamRepo.createTeam(sampleTeamA)
        sessionRepo.saveSession(
            SessionState(
                activeTeamId = sampleTeamA.id,
                lastDestination = NavigationDestination.TEAM_SELECTION,
                updatedAtEpochMillis = 2_000L,
            )
        )

        val result = useCase.execute()

        val restored = assertIs<RestoreSessionResult.Restored>(result)
        assertEquals(NavigationDestination.TEAM_SELECTION, restored.destination)
    }
}
