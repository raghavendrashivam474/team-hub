package com.teamhub.application

import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeContent
import com.teamhub.domain.KnowledgeTitle
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.KnowledgePersistenceException
import com.teamhub.testing.FakeIdGenerator
import com.teamhub.testing.FakeKnowledgeRepository
import com.teamhub.testing.FakeSessionRepository
import com.teamhub.testing.FakeTeamRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CreateKnowledgeEntryUseCaseTest {

    private val sessionRepository = FakeSessionRepository()
    private val teamRepository = FakeTeamRepository()
    private val knowledgeRepository = FakeKnowledgeRepository()
    private val idGenerator = FakeIdGenerator(nextKnowledgeEntryId = "entry-001")
    private val timeProvider = FakeTimeProvider(1_700_000_005_000L)
    private val activeTeamId = TeamId("team-001")

    private val useCase = CreateKnowledgeEntryUseCase(
        sessionRepository = sessionRepository,
        teamRepository = teamRepository,
        knowledgeRepository = knowledgeRepository,
        idGenerator = idGenerator,
        timeProvider = timeProvider,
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
    }

    @Test
    fun createsEntryWithActiveTeamContextCategoryAndTimestamps() = runTest {
        val result = useCase.execute(
            rawTitle = "Architecture Decision Log",
            rawContent = "Hexagonal architecture is mandatory across all subdomains.",
            category = KnowledgeCategory.DECISION,
        )

        val success = assertIs<CreateKnowledgeEntryResult.Success>(result)
        assertEquals("entry-001", success.entry.id.value)
        assertEquals(activeTeamId, success.entry.teamId)
        assertEquals("Architecture Decision Log", success.entry.title.value)
        assertEquals("Hexagonal architecture is mandatory across all subdomains.", success.entry.content.value)
        assertEquals(KnowledgeCategory.DECISION, success.entry.category)
        assertEquals(1_700_000_005_000L, success.entry.createdAtEpochMillis)
        assertEquals(1_700_000_005_000L, success.entry.updatedAtEpochMillis)
        assertEquals(1, knowledgeRepository.storedEntries.size)
        assertEquals(success.entry, knowledgeRepository.storedEntries.single())
    }

    @Test
    fun createsEntryWithoutCategorySuccessfully() = runTest {
        val result = useCase.execute(
            rawTitle = "General Notes",
            rawContent = "Team standalone notes.",
            category = null,
        )

        val success = assertIs<CreateKnowledgeEntryResult.Success>(result)
        assertNull(success.entry.category)
    }

    @Test
    fun rejectsBlankTitleAndPersistsNothing() = runTest {
        val result = useCase.execute(
            rawTitle = "   ",
            rawContent = "Some valid content",
        )

        val error = assertIs<CreateKnowledgeEntryResult.ValidationError>(result)
        assertEquals(KnowledgeValidationError.BLANK_TITLE, error.error)
        assertTrue(knowledgeRepository.storedEntries.isEmpty())
    }

    @Test
    fun rejectsTitleExceedingMaximumLength() = runTest {
        val longTitle = "A".repeat(KnowledgeTitle.MAX_LENGTH + 1)
        val result = useCase.execute(
            rawTitle = longTitle,
            rawContent = "Valid content",
        )

        val error = assertIs<CreateKnowledgeEntryResult.ValidationError>(result)
        assertEquals(KnowledgeValidationError.TITLE_TOO_LONG, error.error)
        assertTrue(knowledgeRepository.storedEntries.isEmpty())
    }

    @Test
    fun rejectsBlankContentAndPersistsNothing() = runTest {
        val result = useCase.execute(
            rawTitle = "Valid Title",
            rawContent = "    ",
        )

        val error = assertIs<CreateKnowledgeEntryResult.ValidationError>(result)
        assertEquals(KnowledgeValidationError.BLANK_CONTENT, error.error)
        assertTrue(knowledgeRepository.storedEntries.isEmpty())
    }

    @Test
    fun rejectsContentExceedingMaximumLength() = runTest {
        val longContent = "A".repeat(KnowledgeContent.MAX_LENGTH + 1)
        val result = useCase.execute(
            rawTitle = "Valid Title",
            rawContent = longContent,
        )

        val error = assertIs<CreateKnowledgeEntryResult.ValidationError>(result)
        assertEquals(KnowledgeValidationError.CONTENT_TOO_LONG, error.error)
        assertTrue(knowledgeRepository.storedEntries.isEmpty())
    }

    @Test
    fun failsWhenSessionIsAbsent() = runTest {
        sessionRepository.clearSession()
        val result = useCase.execute("Title", "Content")
        assertIs<CreateKnowledgeEntryResult.NoActiveTeam>(result)
        assertTrue(knowledgeRepository.storedEntries.isEmpty())
    }

    @Test
    fun failsWhenActiveTeamIdIsNullInSession() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = null,
                lastDestination = NavigationDestination.WELCOME,
                updatedAtEpochMillis = 1_700_000_001_000L,
            )
        )
        val result = useCase.execute("Title", "Content")
        assertIs<CreateKnowledgeEntryResult.NoActiveTeam>(result)
        assertTrue(knowledgeRepository.storedEntries.isEmpty())
    }

    @Test
    fun failsWhenActiveTeamDoesNotExistInTeamRepository() = runTest {
        sessionRepository.saveSession(
            SessionState(
                activeTeamId = TeamId("non-existent"),
                lastDestination = NavigationDestination.WORKSPACE,
                updatedAtEpochMillis = 1_700_000_001_000L,
            )
        )
        val result = useCase.execute("Title", "Content")
        assertIs<CreateKnowledgeEntryResult.ActiveTeamNotFound>(result)
        assertTrue(knowledgeRepository.storedEntries.isEmpty())
    }

    @Test
    fun returnsPersistenceErrorWhenRepositoryFails() = runTest {
        knowledgeRepository.failureOnWrite = KnowledgePersistenceException("Disk IO failure")
        val result = useCase.execute("Title", "Content")
        val error = assertIs<CreateKnowledgeEntryResult.PersistenceError>(result)
        assertEquals("Disk IO failure", error.cause)
    }
}
