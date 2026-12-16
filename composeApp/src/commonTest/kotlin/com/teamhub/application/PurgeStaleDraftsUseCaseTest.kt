package com.teamhub.application

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftType
import com.teamhub.testing.FakeDraftRepository
import com.teamhub.testing.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PurgeStaleDraftsUseCaseTest {

    private val draftRepo = FakeDraftRepository()
    private val timeProvider = FakeTimeProvider(1_000_000_000L)
    private val useCase = PurgeStaleDraftsUseCase(draftRepo, timeProvider)

    @Test
    fun purgesOnlyDraftsExceedingMaxAge() = runTest {
        val maxAge = 100_000L
        val freshDraft = Draft(
            id = DraftId("draft-fresh"),
            type = DraftType.TEAM_CREATION,
            payloadJson = "{}",
            metadata = DraftMetadata(
                createdAtEpochMillis = 999_950_000L,
                updatedAtEpochMillis = 999_950_000L, // 50,000 old (< 100,000)
            ),
        )
        val staleDraft = Draft(
            id = DraftId("draft-stale"),
            type = DraftType.TEAM_CREATION,
            payloadJson = "{}",
            metadata = DraftMetadata(
                createdAtEpochMillis = 999_800_000L,
                updatedAtEpochMillis = 999_800_000L, // 200,000 old (> 100,000)
            ),
        )

        draftRepo.saveDraft(freshDraft)
        draftRepo.saveDraft(staleDraft)

        val result = useCase.execute(maxAgeMillis = maxAge)
        val success = assertIs<PurgeStaleDraftsResult.Success>(result)
        assertEquals(1, success.purgedCount)
        assertEquals(1, draftRepo.listDrafts().size)
        assertEquals(DraftId("draft-fresh"), draftRepo.listDrafts().first().id)
    }
}