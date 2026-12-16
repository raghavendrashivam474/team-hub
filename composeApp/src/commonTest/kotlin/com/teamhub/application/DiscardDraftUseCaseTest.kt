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
import kotlin.test.assertNull

class DiscardDraftUseCaseTest {

    private val draftRepo = FakeDraftRepository()
    private val useCase = DiscardDraftUseCase(draftRepo)

    private val sampleDraft = Draft(
        id = DraftId("draft-001"),
        type = DraftType.TEAM_CREATION,
        payloadJson = """{"name":"Alpha"}""",
        metadata = DraftMetadata(createdAtEpochMillis = 1_000L, updatedAtEpochMillis = 1_000L),
    )

    @Test
    fun discardsDraftByIdSuccessfully() = runTest {
        draftRepo.saveDraft(sampleDraft)
        val result = useCase.discardById(sampleDraft.id)

        assertIs<DiscardDraftResult.Success>(result)
        assertNull(draftRepo.getDraft(sampleDraft.id))
    }

    @Test
    fun discardsDraftsByTypeSuccessfully() = runTest {
        draftRepo.saveDraft(sampleDraft)
        draftRepo.saveDraft(sampleDraft.copy(id = DraftId("draft-002"), type = DraftType.TEAM_CREATION))
        draftRepo.saveDraft(sampleDraft.copy(id = DraftId("draft-003"), type = DraftType.PROJECT_CREATION))

        val result = useCase.discardByType(DraftType.TEAM_CREATION)
        assertIs<DiscardDraftResult.Success>(result)
        assertEquals(1, draftRepo.listDrafts().size)
    }
}