package com.teamhub.application

import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.testing.FakeTeamRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ListTeamsUseCaseTest {

    private val repository = FakeTeamRepository()
    private val useCase = ListTeamsUseCase(repository)

    @Test
    fun returnsEmptyListWhenNoTeamsExist() = runTest {
        val result = useCase.execute()
        val success = assertIs<ListTeamsResult.Success>(result)
        assertEquals(0, success.teams.size)
    }

    @Test
    fun returnsAllTeamsInDeterministicCreationOrder() = runTest {
        val team1 = Team(
            id = TeamId("team-001"),
            name = TeamName.from("Alpha")!!,
            description = null,
            createdAtEpochMillis = 100L,
        )
        val team2 = Team(
            id = TeamId("team-002"),
            name = TeamName.from("Beta")!!,
            description = null,
            createdAtEpochMillis = 200L,
        )
        repository.createTeam(team2)
        repository.createTeam(team1)

        val result = useCase.execute()
        val success = assertIs<ListTeamsResult.Success>(result)
        assertEquals(2, success.teams.size)
        assertEquals("team-001", success.teams[0].id.value)
        assertEquals("team-002", success.teams[1].id.value)
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        repository.failureOnRead = TeamPersistenceException("Disk read error")
        val result = useCase.execute()
        val error = assertIs<ListTeamsResult.PersistenceError>(result)
        assertEquals("Disk read error", error.cause)
    }
}
