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
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UpdateKnowledgeEntryUseCaseTest {

    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val knowledgeRepository = FakeKnowledgeRepository()
    private val timeProvider = FakeTimeProvider(1_700_000_100_000L)
    private val activeTeamId = TeamId("team-001")
    private val otherTeamId = TeamId("team-other")

    private val useCase = UpdateKnowledgeEntryUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        knowledgeRepository = knowledgeRepository,
        timeProvider = timeProvider,
    )

    private val initialEntry = KnowledgeEntry(
        id = KnowledgeEntryId("entry-updatable"),
        teamId = activeTeamId,
        title = KnowledgeTitle.from("Original Title")!!,
        content = KnowledgeContent.from("Original content body.")!!,
        category = KnowledgeCategory.GENERAL,
        createdAtEpochMillis = 1_700_000_000_000L,
        updatedAtEpochMillis = 1_700_000_000_000L,
    )

    private val foreignEntry = KnowledgeEntry(
        id = KnowledgeEntryId("entry-foreign"),
        teamId = otherTeamId,
        title = KnowledgeTitle.from("Foreign Title")!!,
        content = KnowledgeContent.from("Foreign content.")!!,
        category = KnowledgeCategory.TECHNICAL,
        createdAtEpochMillis = 1_700_000_000_000L,
        updatedAtEpochMillis = 1_700_000_000_000L,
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
        knowledgeRepository.createEntry(initialEntry)
        knowledgeRepository.createEntry(foreignEntry)
    }

    @Test
    fun updatesEntryTitleContentCategoryAndTimestamp() = runTest {
        val result = useCase.execute(
            entryId = initialEntry.id,
            rawTitle = "Updated Title",
            rawContent = "Updated content with fresh information.",
            category = KnowledgeCategory.TECHNICAL,
        )

        val success = assertIs<UpdateKnowledgeEntryResult.Success>(result)
        assertEquals("Updated Title", success.entry.title.value)
        assertEquals("Updated content with fresh information.", success.entry.content.value)
        assertEquals(KnowledgeCategory.TECHNICAL, success.entry.category)
        assertEquals(1_700_000_000_000L, success.entry.createdAtEpochMillis)
        assertEquals(1_700_000_100_000L, success.entry.updatedAtEpochMillis)

        val persisted = knowledgeRepository.getEntryById(activeTeamId, initialEntry.id)
        assertEquals(success.entry, persisted)
    }

    @Test
    fun rejectsBlankTitleAndLeavesEntryUnchanged() = runTest {
        val result = useCase.execute(
            entryId = initialEntry.id,
            rawTitle = "   ",
            rawContent = "Valid content",
        )

        val error = assertIs<UpdateKnowledgeEntryResult.ValidationError>(result)
        assertEquals(KnowledgeValidationError.BLANK_TITLE, error.error)

        val unchanged = knowledgeRepository.getEntryById(activeTeamId, initialEntry.id)
        assertEquals(initialEntry, unchanged)
    }

    @Test
    fun rejectsTitleExceedingMaxLength() = runTest {
        val result = useCase.execute(
            entryId = initialEntry.id,
            rawTitle = "T".repeat(KnowledgeTitle.MAX_LENGTH + 1),
            rawContent = "Valid content",
        )

        val error = assertIs<UpdateKnowledgeEntryResult.ValidationError>(result)
        assertEquals(KnowledgeValidationError.TITLE_TOO_LONG, error.error)
    }

    @Test
    fun rejectsBlankContent() = runTest {
        val result = useCase.execute(
            entryId = initialEntry.id,
            rawTitle = "Valid Title",
            rawContent = "   ",
        )

        val error = assertIs<UpdateKnowledgeEntryResult.ValidationError>(result)
        assertEquals(KnowledgeValidationError.BLANK_CONTENT, error.error)
    }

    @Test
    fun returnsNotFoundForNonExistentEntry() = runTest {
        val result = useCase.execute(
            entryId = KnowledgeEntryId("does-not-exist"),
            rawTitle = "New Title",
            rawContent = "New Content",
        )

        assertIs<UpdateKnowledgeEntryResult.NotFound>(result)
    }

    @Test
    fun returnsNotFoundWhenAttemptingToUpdateForeignTeamEntry() = runTest {
        val result = useCase.execute(
            entryId = foreignEntry.id,
            rawTitle = "Hacked Title",
            rawContent = "Hacked Content",
        )

        assertIs<UpdateKnowledgeEntryResult.NotFound>(result)
    }

    @Test
    fun failsWhenNoActiveTeam() = runTest {
        sessionRepository.clearSession()
        val result = useCase.execute(
            entryId = initialEntry.id,
            rawTitle = "Title",
            rawContent = "Content",
        )

        assertIs<UpdateKnowledgeEntryResult.NoActiveTeam>(result)
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        knowledgeRepository.failureOnWrite = KnowledgePersistenceException("Write failed")
        val result = useCase.execute(
            entryId = initialEntry.id,
            rawTitle = "Title",
            rawContent = "Content",
        )

        val error = assertIs<UpdateKnowledgeEntryResult.PersistenceError>(result)
        assertEquals("Write failed", error.cause)
    }
}
