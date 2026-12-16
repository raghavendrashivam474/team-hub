package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.SessionPersistenceException
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTeamRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class SwitchActiveTeamUseCaseTest {

    private val teamRepo = FakeTeamRepository()
    private val sessionRepo = FakeSessionRepository()
    private val timeProvider = FakeTimeProvider(2_500_000L)
    private val useCase = SwitchActiveTeamUseCase(teamRepo, sessionRepo, timeProvider)

    private val teamA = Team(
        id = TeamId("team-a"),
        name = TeamName.from("Team Alpha")!!,
        description = null,
        createdAtEpochMillis = 1_000L,
    )
    private val teamB = Team(
        id = TeamId("team-b"),
        name = TeamName.from("Team Beta")!!,
        description = null,
        createdAtEpochMillis = 2_000L,
    )

    @Test
    fun successfullySwitchesActiveTeamAndPreservesUnrelatedSessionFields() = runTest {
        teamRepo.createTeam(teamA)
        teamRepo.createTeam(teamB)
        sessionRepo.saveSession(
            SessionState(
                activeTeamId = teamA.id,
                lastDestination = NavigationDestination.WORKSPACE,
                screenContextJson = """{"sidebarState":"collapsed"}""",
                updatedAtEpochMillis = 1_000_000L,
            )
        )

        val result = useCase.execute(teamB.id)

        val success = assertIs<SwitchActiveTeamResult.Success>(result)
        assertEquals(teamB, success.team)
        assertEquals(teamB.id, success.session.activeTeamId)
        assertEquals(NavigationDestination.WORKSPACE, success.session.lastDestination)
        assertEquals("""{"sidebarState":"collapsed"}""", success.session.screenContextJson)
        assertEquals(2_500_000L, success.session.updatedAtEpochMillis)

        // Verify persisted
        val saved = sessionRepo.getSession()
        assertNotNull(saved)
        assertEquals(teamB.id, saved.activeTeamId)
    }

    @Test
    fun rejectsNonExistentTeamWithoutUpdatingSession() = runTest {
        teamRepo.createTeam(teamA)
        sessionRepo.saveSession(
            SessionState(
                activeTeamId = teamA.id,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_000_000L,
            )
        )

        val result = useCase.execute(TeamId("non-existent"))

        assertIs<SwitchActiveTeamResult.TeamNotFound>(result)
        assertEquals(teamA.id, sessionRepo.getSession()?.activeTeamId)
    }

    @Test
    fun reportsPersistenceErrorWhenSessionWriteFails() = runTest {
        teamRepo.createTeam(teamA)
        sessionRepo.failureOnWrite = SessionPersistenceException("Failed to write session")

        val result = useCase.execute(teamA.id)

        val error = assertIs<SwitchActiveTeamResult.PersistenceError>(result)
        assertEquals("Failed to write session", error.cause)
    }
}
