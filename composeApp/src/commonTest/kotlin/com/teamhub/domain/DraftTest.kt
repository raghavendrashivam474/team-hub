package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DraftTest {

    private val sampleDraftId = DraftId("draft-team-001")

    @Test
    fun blankDraftIdThrowsException() {
        assertFailsWith<IllegalArgumentException> { DraftId("") }
        assertFailsWith<IllegalArgumentException> { DraftId("   \t\n  ") }
    }

    @Test
    fun validDraftRetainsProperties() {
        val metadata = DraftMetadata(
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_200L,
            status = DraftStatus.ACTIVE,
        )
        val draft = Draft(
            id = sampleDraftId,
            type = DraftType.TEAM_CREATION,
            payloadJson = """{"name":"Apollo"}""",
            metadata = metadata,
        )

        assertEquals(sampleDraftId, draft.id)
        assertEquals(DraftType.TEAM_CREATION, draft.type)
        assertEquals("""{"name":"Apollo"}""", draft.payloadJson)
        assertEquals(DraftStatus.ACTIVE, draft.metadata.status)
    }

    @Test
    fun blankPayloadThrowsException() {
        val metadata = DraftMetadata(createdAtEpochMillis = 1_000L, updatedAtEpochMillis = 1_000L)
        assertFailsWith<IllegalArgumentException> {
            Draft(
                id = sampleDraftId,
                type = DraftType.TEAM_CREATION,
                payloadJson = "   ",
                metadata = metadata,
            )
        }
    }

    @Test
    fun updatedAtPrecedingCreatedAtThrowsException() {
        assertFailsWith<IllegalArgumentException> {
            DraftMetadata(
                createdAtEpochMillis = 2_000L,
                updatedAtEpochMillis = 1_000L,
            )
        }
    }

    @Test
    fun lifecycleStateTransitionsBehaveCorrectly() {
        val initial = Draft(
            id = sampleDraftId,
            type = DraftType.TEAM_CREATION,
            payloadJson = """{"name":"Alpha"}""",
            metadata = DraftMetadata(createdAtEpochMillis = 1_000L, updatedAtEpochMillis = 1_000L),
        )

        val saved = initial.markSaved(1_500L)
        assertEquals(DraftStatus.SAVED, saved.metadata.status)
        assertEquals(1_500L, saved.metadata.updatedAtEpochMillis)

        val updated = saved.updateContent("""{"name":"Beta"}""", 2_000L)
        assertEquals(DraftStatus.ACTIVE, updated.metadata.status)
        assertEquals("""{"name":"Beta"}""", updated.payloadJson)
        assertEquals(2_000L, updated.metadata.updatedAtEpochMillis)

        val recoverable = updated.markRecoverable()
        assertEquals(DraftStatus.RECOVERABLE, recoverable.metadata.status)

        val discarded = recoverable.markDiscarded(2_500L)
        assertEquals(DraftStatus.DISCARDED, discarded.metadata.status)
        assertEquals(2_500L, discarded.metadata.updatedAtEpochMillis)
    }

    @Test
    fun staleDraftDetectionClassifiesCorrectly() {
        val sevenDaysMillis = 7L * 24L * 60L * 60L * 1000L
        val metadata = DraftMetadata(
            createdAtEpochMillis = 1_000_000L,
            updatedAtEpochMillis = 1_000_000L,
        )

        assertFalse(metadata.isStale(nowEpochMillis = 1_000_000L + 1_000L))
        assertFalse(metadata.isStale(nowEpochMillis = 1_000_000L + sevenDaysMillis - 1L))
        assertTrue(metadata.isStale(nowEpochMillis = 1_000_000L + sevenDaysMillis))
        assertTrue(metadata.isStale(nowEpochMillis = 1_000_000L + sevenDaysMillis + 50_000L))
    }
}