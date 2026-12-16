package com.teamhub.application

import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.TeamId
import com.teamhub.ports.SessionPersistenceException
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SaveSessionUseCaseTest {

    private val sessionRepo = FakeSessionRepository()
    private val timeProvider = FakeTimeProvider(1_700_000_000_000L)
    private val useCase = SaveSessionUseCase(sessionRepo, timeProvider)

    @Test
    fun savesSessionSuccessfully() = runTest {
        val result = useCase.execute(
            destination = NavigationDestination.WORKSPACE,
            activeTeamId = TeamId("team-001"),
            screenContextJson = """{"tab":"projects"}""",
        )

        val success = assertIs<SaveSessionResult.Success>(result)
        assertEquals(NavigationDestination.WORKSPACE, success.session.lastDestination)
        assertEquals(TeamId("team-001"), success.session.activeTeamId)
        assertEquals(1_700_000_000_000L, success.session.updatedAtEpochMillis)
        assertEquals(success.session, sessionRepo.storedSession)
    }

    @Test
    fun translatesPersistenceException() = runTest {
        sessionRepo.failureOnWrite = SessionPersistenceException("Disk write error")
        val result = useCase.execute(destination = NavigationDestination.WELCOME)

        val error = assertIs<SaveSessionResult.PersistenceError>(result)
        assertEquals("Disk write error", error.cause)
    }
}