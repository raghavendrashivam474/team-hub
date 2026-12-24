package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class KnowledgeContentTest {

    @Test
    fun acceptsValidContentAndTrimsWhitespace() {
        val content = KnowledgeContent.from("  This is durable team documentation.  ")
        assertNotNull(content)
        assertEquals("This is durable team documentation.", content.value)
    }

    @Test
    fun rejectsBlankOrEmptyContent() {
        assertNull(KnowledgeContent.from(""))
        assertNull(KnowledgeContent.from("   "))
        assertNull(KnowledgeContent.from("\n\t"))
    }

    @Test
    fun acceptsContentAtExactMaxLength() {
        val exactMax = "C".repeat(KnowledgeContent.MAX_LENGTH)
        val content = KnowledgeContent.from(exactMax)
        assertNotNull(content)
        assertEquals(KnowledgeContent.MAX_LENGTH, content.value.length)
    }

    @Test
    fun rejectsContentExceedingMaxLength() {
        val overMax = "C".repeat(KnowledgeContent.MAX_LENGTH + 1)
        assertNull(KnowledgeContent.from(overMax))
    }
}
