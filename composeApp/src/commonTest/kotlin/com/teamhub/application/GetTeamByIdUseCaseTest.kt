package com.teamhub.application

import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.testing.FakeTeamRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GetTeamByIdUseCaseTest {

    private val repository = FakeTeamRepository()
    private val useCase = GetTeamByIdUseCase(repository)

    @Test
    fun returnsFoundWhenTeamExists() = runTest {
        val team = Team(
            id = TeamId("team-target"),
            name = TeamName.from("Target Team")!!,
            description = null,
            createdAtEpochMillis = 1_000L,
        )
        repository.createTeam(team)

        val result = useCase.execute(TeamId("team-target"))
        val found = assertIs<GetTeamByIdResult.Found>(result)
        assertEquals(team, found.team)
    }

    @Test
    fun returnsNotFoundWhenTeamDoesNotExist() = runTest {
        val result = useCase.execute(TeamId("team-unknown"))
        assertIs<GetTeamByIdResult.NotFound>(result)
    }

    @Test
    fun returnsPersistenceErrorOnFailure() = runTest {
        repository.failureOnRead = TeamPersistenceException("Storage failure")
        val result = useCase.execute(TeamId("team-err"))
        val error = assertIs<GetTeamByIdResult.PersistenceError>(result)
        assertEquals("Storage failure", error.cause)
    }
}
