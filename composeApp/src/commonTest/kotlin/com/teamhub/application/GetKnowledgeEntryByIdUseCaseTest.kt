package com.teamhub.application

import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeContent
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.KnowledgeTitle
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.KnowledgePersistenceException
import com.teamhub.testing.FakeKnowledgeRepository
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTeamRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GetKnowledgeEntryByIdUseCaseTest {

    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val knowledgeRepository = FakeKnowledgeRepository()
    private val activeTeamId = TeamId("team-001")
    private val otherTeamId = TeamId("team-other")

    private val useCase = GetKnowledgeEntryByIdUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        knowledgeRepository = knowledgeRepository,
    )

    private val entry = KnowledgeEntry(
        id = KnowledgeEntryId("entry-target"),
        teamId = activeTeamId,
        title = KnowledgeTitle.from("Target Document")!!,
        content = KnowledgeContent.from("Content of target entry.")!!,
        category = KnowledgeCategory.REFERENCE,
        createdAtEpochMillis = 1_000L,
        updatedAtEpochMillis = 2_000L,
    )

    private val otherEntry = KnowledgeEntry(
        id = KnowledgeEntryId("entry-other"),
        teamId = otherTeamId,
        title = KnowledgeTitle.from("Other Document")!!,
        content = KnowledgeContent.from("Foreign team content.")!!,
        category = KnowledgeCategory.REFERENCE,
        createdAtEpochMillis = 1_000L,
        updatedAtEpochMillis = 2_000L,
    )

    @BeforeTest
    fun setUp() = runTest {
        teamRepository.createTeam(
            Team(
                id = activeTeamId,
                name = TeamName.from("Alpha Builders")!!,
                description = TeamDescription.fromNullable("Engineering organization"),
                createdAtEpochMillis = 1_700_000_000_000L,
            )
        )
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = activeTeamId,
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_700_000_001_000L,
            )
        )
        knowledgeRepository.createEntry(entry)
        knowledgeRepository.createEntry(otherEntry)
    }

    @Test
    fun retrievesExistingEntrySuccessfully() = runTest {
        val result = useCase.execute(entry.id)
        val success = assertIs<GetKnowledgeEntryByIdResult.Success>(result)
        assertEquals(entry, success.entry)
    }

    @Test
    fun returnsNotFoundForNonExistentId() = runTest {
        val result = useCase.execute(KnowledgeEntryId("does-not-exist"))
        assertIs<GetKnowledgeEntryByIdResult.NotFound>(result)
    }

    @Test
    fun returnsNotFoundForEntryBelongingToAnotherTeam() = runTest {
        val result = useCase.execute(otherEntry.id)
        assertIs<GetKnowledgeEntryByIdResult.NotFound>(result)
    }

    @Test
    fun failsWhenNoActiveTeam() = runTest {
        sessionRepository.clearSession()
        val result = useCase.execute(entry.id)
        assertIs<GetKnowledgeEntryByIdResult.NoActiveTeam>(result)
    }

    @Test
    fun failsWhenActiveTeamNotFound() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = TeamId("non-existent"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_000L,
            )
        )
        val result = useCase.execute(entry.id)
        assertIs<GetKnowledgeEntryByIdResult.ActiveTeamNotFound>(result)
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        knowledgeRepository.failureOnRead = KnowledgePersistenceException("Read error")
        val result = useCase.execute(entry.id)
        val error = assertIs<GetKnowledgeEntryByIdResult.PersistenceError>(result)
        assertEquals("Read error", error.cause)
    }
}
