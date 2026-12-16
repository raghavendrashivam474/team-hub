package com.teamhub.application

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftType
import com.teamhub.testing.FakeDraftRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GetDraftUseCaseTest {

    private val draftRepo = FakeDraftRepository()
    private val useCase = GetDraftUseCase(draftRepo)

    private val sampleDraft = Draft(
        id = DraftId("draft-001"),
        type = DraftType.TEAM_CREATION,
        associatedRecordId = "team-rec-123",
        payloadJson = """{"name":"Team Delta"}""",
        metadata = DraftMetadata(createdAtEpochMillis = 1_000L, updatedAtEpochMillis = 1_200L),
    )

    @Test
    fun returnsFoundWhenDraftExists() = runTest {
        draftRepo.saveDraft(sampleDraft)
        val result = useCase.getById(sampleDraft.id)

        val found = assertIs<GetDraftResult.Found>(result)
        assertEquals(sampleDraft, found.draft)
    }

    @Test
    fun returnsNotFoundWhenMissing() = runTest {
        val result = useCase.getById(DraftId("non-existent"))
        assertIs<GetDraftResult.NotFound>(result)
    }

    @Test
    fun retrievesLatestByType() = runTest {
        draftRepo.saveDraft(sampleDraft)
        val newerDraft = sampleDraft.copy(
            id = DraftId("draft-002"),
            metadata = sampleDraft.metadata.copy(updatedAtEpochMillis = 2_000L),
        )
        draftRepo.saveDraft(newerDraft)

        val result = useCase.getLatestByType(DraftType.TEAM_CREATION)
        val found = assertIs<GetDraftResult.Found>(result)
        assertEquals(DraftId("draft-002"), found.draft.id)
    }

    @Test
    fun retrievesByAssociatedRecordId() = runTest {
        draftRepo.saveDraft(sampleDraft)
        val result = useCase.getByAssociatedRecord("team-rec-123")

        val found = assertIs<GetDraftResult.Found>(result)
        assertEquals(sampleDraft, found.draft)
    }
}