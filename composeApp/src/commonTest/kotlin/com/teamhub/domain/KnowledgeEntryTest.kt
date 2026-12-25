package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KnowledgeEntryTest {

    private val entryId = KnowledgeEntryId("entry-001")
    private val teamId = TeamId("team-alpha")
    private val title = KnowledgeTitle.from("Standard Operating Procedure")!!
    private val content = KnowledgeContent.from("Follow this step-by-step process.")!!

    @Test
    fun constructsValidKnowledgeEntry() {
        val entry = KnowledgeEntry(
            id = entryId,
            teamId = teamId,
            title = title,
            content = content,
            category = KnowledgeCategory.PROCESS,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_000L,
        )

        assertEquals(entryId, entry.id)
        assertEquals(teamId, entry.teamId)
        assertEquals(title, entry.title)
        assertEquals(content, entry.content)
        assertEquals(KnowledgeCategory.PROCESS, entry.category)
        assertEquals(1_000L, entry.createdAtEpochMillis)
        assertEquals(1_000L, entry.updatedAtEpochMillis)
    }

    @Test
    fun updatedCreatesNewImmutableInstancePreservingIdentityAndCreationTimestamp() {
        val initial = KnowledgeEntry(
            id = entryId,
            teamId = teamId,
            title = title,
            content = content,
            category = KnowledgeCategory.GENERAL,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_000L,
        )

        val newTitle = KnowledgeTitle.from("Updated Protocol")!!
        val newContent = KnowledgeContent.from("Revised team steps.")!!
        val updated = initial.updated(
            title = newTitle,
            content = newContent,
            category = KnowledgeCategory.TECHNICAL,
            updatedAtEpochMillis = 2_500L,
        )

        assertEquals(entryId, updated.id)
        assertEquals(teamId, updated.teamId)
        assertEquals(1_000L, updated.createdAtEpochMillis)
        assertEquals(newTitle, updated.title)
        assertEquals(newContent, updated.content)
        assertEquals(KnowledgeCategory.TECHNICAL, updated.category)
        assertEquals(2_500L, updated.updatedAtEpochMillis)
    }

    @Test
    fun rejectsNegativeOrZeroCreationTimestamp() {
        assertFailsWith<IllegalArgumentException> {
            KnowledgeEntry(
                id = entryId,
                teamId = teamId,
                title = title,
                content = content,
                category = null,
                createdAtEpochMillis = 0L,
                updatedAtEpochMillis = 1_000L,
            )
        }
    }

    @Test
    fun rejectsUpdatedTimestampEarlierThanCreationTimestamp() {
        assertFailsWith<IllegalArgumentException> {
            KnowledgeEntry(
                id = entryId,
                teamId = teamId,
                title = title,
                content = content,
                category = null,
                createdAtEpochMillis = 2_000L,
                updatedAtEpochMillis = 1_000L,
            )
        }
    }
}
