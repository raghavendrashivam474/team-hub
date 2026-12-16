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

class GetCurrentTeamUseCaseTest {

    private val repository = FakeTeamRepository()
    private val useCase = GetCurrentTeamUseCase(repository)

    private fun sampleTeam() = Team(
        id = TeamId("team-001"),
        name = TeamName.from("Apollo Builders")!!,
        description = null,
        createdAtEpochMillis = 1_700_000_000_000L,
    )

    @Test
    fun returnsFoundForPersistedTeam() = runTest {
        repository.storedTeams.add(sampleTeam())

        val result = useCase.execute()

        val found = assertIs<CurrentTeamResult.Found>(result)
        assertEquals("team-001", found.team.id.value)
        assertEquals("Apollo Builders", found.team.name.value)
    }

    @Test
    fun returnsNoTeamWhenNothingIsPersisted() = runTest {
        val result = useCase.execute()

        assertIs<CurrentTeamResult.NoTeam>(result)
    }

    @Test
    fun reportsReadFailureExplicitly() = runTest {
        repository.failureOnRead = TeamPersistenceException("disk unreadable")

        val result = useCase.execute()

        val unavailable = assertIs<CurrentTeamResult.Unavailable>(result)
        assertEquals("disk unreadable", unavailable.cause)
    }
}