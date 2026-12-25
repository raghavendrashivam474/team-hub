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
import kotlin.test.assertNull

class DeleteKnowledgeEntryUseCaseTest {

    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val knowledgeRepository = FakeKnowledgeRepository()
    private val activeTeamId = TeamId("team-001")
    private val otherTeamId = TeamId("team-other")

    private val useCase = DeleteKnowledgeEntryUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        knowledgeRepository = knowledgeRepository,
    )

    private val entry = KnowledgeEntry(
        id = KnowledgeEntryId("entry-deletable"),
        teamId = activeTeamId,
        title = KnowledgeTitle.from("Temporary Playbook")!!,
        content = KnowledgeContent.from("Content slated for deletion.")!!,
        category = KnowledgeCategory.PROCESS,
        createdAtEpochMillis = 1_000L,
        updatedAtEpochMillis = 1_000L,
    )

    private val foreignEntry = KnowledgeEntry(
        id = KnowledgeEntryId("entry-foreign"),
        teamId = otherTeamId,
        title = KnowledgeTitle.from("Foreign Playbook")!!,
        content = KnowledgeContent.from("Cannot be deleted by active team.")!!,
        category = KnowledgeCategory.PROCESS,
        createdAtEpochMillis = 1_000L,
        updatedAtEpochMillis = 1_000L,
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
        knowledgeRepository.createEntry(foreignEntry)
    }

    @Test
    fun deletesEntrySuccessfully() = runTest {
        val result = useCase.execute(entry.id)
        val success = assertIs<DeleteKnowledgeEntryResult.Success>(result)
        assertEquals(entry.id, success.entryId)
        assertNull(knowledgeRepository.getEntryById(activeTeamId, entry.id))
    }

    @Test
    fun returnsNotFoundForNonExistentEntry() = runTest {
        val result = useCase.execute(KnowledgeEntryId("does-not-exist"))
        assertIs<DeleteKnowledgeEntryResult.NotFound>(result)
    }

    @Test
    fun returnsNotFoundAndPreservesForeignTeamEntry() = runTest {
        val result = useCase.execute(foreignEntry.id)
        assertIs<DeleteKnowledgeEntryResult.NotFound>(result)
        assertEquals(foreignEntry, knowledgeRepository.getEntryById(otherTeamId, foreignEntry.id))
    }

    @Test
    fun failsWhenNoActiveTeam() = runTest {
        sessionRepository.clearSession()
        val result = useCase.execute(entry.id)
        assertIs<DeleteKnowledgeEntryResult.NoActiveTeam>(result)
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        knowledgeRepository.failureOnWrite = KnowledgePersistenceException("Delete failed")
        val result = useCase.execute(entry.id)
        val error = assertIs<DeleteKnowledgeEntryResult.PersistenceError>(result)
        assertEquals("Delete failed", error.cause)
    }
}
