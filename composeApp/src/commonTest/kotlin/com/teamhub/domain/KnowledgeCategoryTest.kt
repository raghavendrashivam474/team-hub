package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KnowledgeCategoryTest {

    @Test
    fun parsesValidCategoryIgnoringCaseAndWhitespace() {
        assertEquals(KnowledgeCategory.GENERAL, KnowledgeCategory.fromString("general"))
        assertEquals(KnowledgeCategory.TECHNICAL, KnowledgeCategory.fromString("  TECHNICAL  "))
        assertEquals(KnowledgeCategory.DECISION, KnowledgeCategory.fromString("Decision"))
        assertEquals(KnowledgeCategory.PROCESS, KnowledgeCategory.fromString("process"))
        assertEquals(KnowledgeCategory.REFERENCE, KnowledgeCategory.fromString("REFERENCE"))
    }

    @Test
    fun returnsNullForInvalidOrNullString() {
        assertNull(KnowledgeCategory.fromString(null))
        assertNull(KnowledgeCategory.fromString(""))
        assertNull(KnowledgeCategory.fromString("UNKNOWN_CAT"))
    }
}
