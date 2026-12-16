package com.teamhub.application

import com.teamhub.domain.DraftStatus
import com.teamhub.domain.DraftType
import com.teamhub.ports.DraftPersistenceException
import com.teamhub.testing.FakeDraftRepository
import com.teamhub.testing.FakeIdGenerator
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SaveDraftUseCaseTest {

    private val draftRepo = FakeDraftRepository()
    private val idGen = FakeIdGenerator(nextDraftId = "draft-custom-001")
    private val timeProvider = FakeTimeProvider(1_500L)
    private val useCase = SaveDraftUseCase(draftRepo, idGen, timeProvider)

    @Test
    fun rejectsBlankPayload() = runTest {
        val result = useCase.execute(
            type = DraftType.TEAM_CREATION,
            payloadJson = "   \n\t ",
        )
        assertIs<SaveDraftResult.ValidationError>(result)
    }

    @Test
    fun createsNewDraftWhenNoneExists() = runTest {
        val result = useCase.execute(
            type = DraftType.TEAM_CREATION,
            payloadJson = """{"name":"Apollo"}""",
        )

        val success = assertIs<SaveDraftResult.Success>(result)
        assertEquals("draft-custom-001", success.draft.id.value)
        assertEquals(DraftType.TEAM_CREATION, success.draft.type)
        assertEquals(DraftStatus.SAVED, success.draft.metadata.status)
        assertEquals(1_500L, success.draft.metadata.createdAtEpochMillis)
    }

    @Test
    fun updatesExistingDraftContentAndTimestamp() = runTest {
        val initial = useCase.execute(
            type = DraftType.TEAM_CREATION,
            payloadJson = """{"name":"Apollo"}""",
        )
        val initialDraft = (initial as SaveDraftResult.Success).draft

        timeProvider.fixedMillis = 2_500L
        val updateResult = useCase.execute(
            draftId = initialDraft.id,
            type = DraftType.TEAM_CREATION,
            payloadJson = """{"name":"Apollo Builders","desc":"Ecosystem"}""",
        )

        val success = assertIs<SaveDraftResult.Success>(updateResult)
        assertEquals(initialDraft.id, success.draft.id)
        assertEquals("""{"name":"Apollo Builders","desc":"Ecosystem"}""", success.draft.payloadJson)
        assertEquals(1_500L, success.draft.metadata.createdAtEpochMillis)
        assertEquals(2_500L, success.draft.metadata.updatedAtEpochMillis)
    }

    @Test
    fun handlesPersistenceErrors() = runTest {
        draftRepo.failureOnWrite = DraftPersistenceException("Database locked")
        val result = useCase.execute(
            type = DraftType.TEAM_CREATION,
            payloadJson = """{"name":"Apollo"}""",
        )

        val error = assertIs<SaveDraftResult.PersistenceError>(result)
        assertEquals("Database locked", error.cause)
    }
}