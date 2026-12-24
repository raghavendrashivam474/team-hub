package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class KnowledgeTitleTest {

    @Test
    fun acceptsValidTitleAndTrimsWhitespace() {
        val title = KnowledgeTitle.from("  Architecture Decision Record  ")
        assertNotNull(title)
        assertEquals("Architecture Decision Record", title.value)
    }

    @Test
    fun rejectsBlankOrEmptyTitle() {
        assertNull(KnowledgeTitle.from(""))
        assertNull(KnowledgeTitle.from("   "))
        assertNull(KnowledgeTitle.from("\t\n"))
    }

    @Test
    fun acceptsTitleAtExactMaxLength() {
        val exactMax = "A".repeat(KnowledgeTitle.MAX_LENGTH)
        val title = KnowledgeTitle.from(exactMax)
        assertNotNull(title)
        assertEquals(KnowledgeTitle.MAX_LENGTH, title.value.length)
    }

    @Test
    fun rejectsTitleExceedingMaxLength() {
        val overMax = "A".repeat(KnowledgeTitle.MAX_LENGTH + 1)
        assertNull(KnowledgeTitle.from(overMax))
    }
}
