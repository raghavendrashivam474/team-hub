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

class UpdateTeamUseCaseTest {

    private val repository = FakeTeamRepository()
    private val useCase = UpdateTeamUseCase(repository)

    private val existingTeam = Team(
        id = TeamId("team-001"),
        name = TeamName.from("Original Name")!!,
        description = TeamDescription.fromNullable("Original Description"),
        createdAtEpochMillis = 1_000L,
    )

    @Test
    fun successfullyUpdatesNameAndDescriptionPreservingIdAndTimestamp() = runTest {
        repository.createTeam(existingTeam)

        val result = useCase.execute(
            id = existingTeam.id,
            rawName = "Updated Identity",
            rawDescription = "Refined purpose statement",
        )

        val success = assertIs<UpdateTeamResult.Success>(result)
        assertEquals(existingTeam.id, success.updatedTeam.id)
        assertEquals("Updated Identity", success.updatedTeam.name.value)
        assertEquals("Refined purpose statement", success.updatedTeam.description?.value)
        assertEquals(1_000L, success.updatedTeam.createdAtEpochMillis)

        // Confirm updated in repository
        val stored = repository.getTeamById(existingTeam.id)
        assertEquals("Updated Identity", stored?.name?.value)
    }

    @Test
    fun rejectsBlankNameWithValidationError() = runTest {
        repository.createTeam(existingTeam)

        val result = useCase.execute(
            id = existingTeam.id,
            rawName = "   ",
            rawDescription = "Some description",
        )

        val validation = assertIs<UpdateTeamResult.ValidationError>(result)
        assertEquals(TeamValidationError.BLANK_TEAM_NAME, validation.error)
    }

    @Test
    fun returnsNotFoundWhenTargetTeamDoesNotExist() = runTest {
        val result = useCase.execute(
            id = TeamId("non-existent"),
            rawName = "Valid Name",
            rawDescription = null,
        )

        assertIs<UpdateTeamResult.NotFound>(result)
    }

    @Test
    fun returnsPersistenceErrorWhenUpdateFails() = runTest {
        repository.createTeam(existingTeam)
        repository.failureOnWrite = TeamPersistenceException("Write failed")

        val result = useCase.execute(
            id = existingTeam.id,
            rawName = "Valid Name",
            rawDescription = null,
        )

        val error = assertIs<UpdateTeamResult.PersistenceError>(result)
        assertEquals("Write failed", error.cause)
    }
}
