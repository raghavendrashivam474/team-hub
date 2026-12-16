package com.teamhub.application

import com.teamhub.ports.TeamPersistenceException
import com.teamhub.testing.FakeIdGenerator
import com.teamhub.testing.FakeTeamRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CreateTeamUseCaseTest {

    private val repository = FakeTeamRepository()
    private val useCase = CreateTeamUseCase(
        teamRepository = repository,
        idGenerator = FakeIdGenerator("team-001"),
        timeProvider = FakeTimeProvider(1_700_000_000_000L),
    )

    @Test
    fun persistsTeamWithGeneratedIdentityAndCreationTimestamp() = runTest {
        val result = useCase.execute("Apollo Builders", "A persistent home for builders.")

        val success = assertIs<CreateTeamResult.Success>(result)
        assertEquals("team-001", success.team.id.value)
        assertEquals("Apollo Builders", success.team.name.value)
        assertEquals("A persistent home for builders.", success.team.description?.value)
        assertEquals(1_700_000_000_000L, success.team.createdAtEpochMillis)
        assertEquals(1, repository.storedTeams.size)
        assertEquals(success.team, repository.storedTeams.single())
    }

    @Test
    fun rejectsBlankNameAndPersistsNothing() = runTest {
        val result = useCase.execute("")

        val error = assertIs<CreateTeamResult.ValidationError>(result)
        assertEquals(TeamValidationError.BLANK_TEAM_NAME, error.error)
        assertTrue(repository.storedTeams.isEmpty())
    }

    @Test
    fun rejectsWhitespaceOnlyNameAndPersistsNothing() = runTest {
        val result = useCase.execute("   ")

        assertIs<CreateTeamResult.ValidationError>(result)
        assertTrue(repository.storedTeams.isEmpty())
    }

    @Test
    fun normalizesNameBeforePersisting() = runTest {
        val result = useCase.execute("  Apollo Builders  ")

        val success = assertIs<CreateTeamResult.Success>(result)
        assertEquals("Apollo Builders", success.team.name.value)
    }

    @Test
    fun blankDescriptionIsStoredAsNull() = runTest {
        val result = useCase.execute("Apollo Builders", "   ")

        val success = assertIs<CreateTeamResult.Success>(result)
        assertNull(success.team.description)
    }

    @Test
    fun omittedDescriptionIsStoredAsNull() = runTest {
        val result = useCase.execute("Apollo Builders")

        val success = assertIs<CreateTeamResult.Success>(result)
        assertNull(success.team.description)
    }

    @Test
    fun normalizesDescriptionBeforePersisting() = runTest {
        val result = useCase.execute("Apollo Builders", "  Home for builders.  ")

        val success = assertIs<CreateTeamResult.Success>(result)
        assertEquals("Home for builders.", success.team.description?.value)
    }

    @Test
    fun persistenceFailureIsReportedNotSwallowedAsSuccess() = runTest {
        repository.failureOnWrite = TeamPersistenceException("database is locked")

        val result = useCase.execute("Apollo Builders")

        val error = assertIs<CreateTeamResult.PersistenceError>(result)
        assertEquals("database is locked", error.cause)
        assertTrue(repository.storedTeams.isEmpty())
    }
}