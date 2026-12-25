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

class GetKnowledgeEntriesUseCaseTest {

    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val knowledgeRepository = FakeKnowledgeRepository()
    private val activeTeamId = TeamId("team-001")
    private val otherTeamId = TeamId("team-other")

    private val useCase = GetKnowledgeEntriesUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        knowledgeRepository = knowledgeRepository,
    )

    private val entry1 = KnowledgeEntry(
        id = KnowledgeEntryId("entry-1"),
        teamId = activeTeamId,
        title = KnowledgeTitle.from("Architecture Standard")!!,
        content = KnowledgeContent.from("Hexagonal architecture patterns.")!!,
        category = KnowledgeCategory.TECHNICAL,
        createdAtEpochMillis = 1_000L,
        updatedAtEpochMillis = 2_000L,
    )

    private val entry2 = KnowledgeEntry(
        id = KnowledgeEntryId("entry-2"),
        teamId = activeTeamId,
        title = KnowledgeTitle.from("Sprint Process")!!,
        content = KnowledgeContent.from("Sprint review and retrospective guidelines.")!!,
        category = KnowledgeCategory.PROCESS,
        createdAtEpochMillis = 1_000L,
        updatedAtEpochMillis = 3_000L,
    )

    private val otherTeamEntry = KnowledgeEntry(
        id = KnowledgeEntryId("entry-3"),
        teamId = otherTeamId,
        title = KnowledgeTitle.from("Other Architecture")!!,
        content = KnowledgeContent.from("Isolated team content.")!!,
        category = KnowledgeCategory.TECHNICAL,
        createdAtEpochMillis = 1_000L,
        updatedAtEpochMillis = 4_000L,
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
        knowledgeRepository.createEntry(entry1)
        knowledgeRepository.createEntry(entry2)
        knowledgeRepository.createEntry(otherTeamEntry)
    }

    @Test
    fun retrievesAllEntriesForActiveTeamExcludingOtherTeams() = runTest {
        val result = useCase.execute()
        val success = assertIs<GetKnowledgeEntriesResult.Success>(result)
        assertEquals(2, success.entries.size)
        // Ordered by updatedAtEpochMillis DESC
        assertEquals(entry2.id, success.entries[0].id)
        assertEquals(entry1.id, success.entries[1].id)
    }

    @Test
    fun filtersEntriesByCategory() = runTest {
        val result = useCase.execute(category = KnowledgeCategory.TECHNICAL)
        val success = assertIs<GetKnowledgeEntriesResult.Success>(result)
        assertEquals(1, success.entries.size)
        assertEquals(entry1.id, success.entries.single().id)
    }

    @Test
    fun searchesEntriesMatchingTitleOrContent() = runTest {
        val result = useCase.execute(query = "retrospective")
        val success = assertIs<GetKnowledgeEntriesResult.Success>(result)
        assertEquals(1, success.entries.size)
        assertEquals(entry2.id, success.entries.single().id)
    }

    @Test
    fun searchesWithCategoryFilterCombined() = runTest {
        val result = useCase.execute(query = "Architecture", category = KnowledgeCategory.TECHNICAL)
        val success = assertIs<GetKnowledgeEntriesResult.Success>(result)
        assertEquals(1, success.entries.size)
        assertEquals(entry1.id, success.entries.single().id)
    }

    @Test
    fun returnsEmptyListWhenQueryDoesNotMatch() = runTest {
        val result = useCase.execute(query = "NonExistentTerm")
        val success = assertIs<GetKnowledgeEntriesResult.Success>(result)
        assertEquals(0, success.entries.size)
    }

    @Test
    fun failsWhenNoActiveTeam() = runTest {
        sessionRepository.clearSession()
        val result = useCase.execute()
        assertIs<GetKnowledgeEntriesResult.NoActiveTeam>(result)
    }

    @Test
    fun failsWhenActiveTeamNotFound() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = TeamId("missing"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_000L,
            )
        )
        val result = useCase.execute()
        assertIs<GetKnowledgeEntriesResult.ActiveTeamNotFound>(result)
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        knowledgeRepository.failureOnRead = KnowledgePersistenceException("Query failed")
        val result = useCase.execute()
        val error = assertIs<GetKnowledgeEntriesResult.PersistenceError>(result)
        assertEquals("Query failed", error.cause)
    }
}
