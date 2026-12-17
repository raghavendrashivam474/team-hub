package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProjectIdTest {

    @Test
    fun validIdPreservesExactValue() {
        val id = ProjectId("project-alpha-001")
        assertEquals("project-alpha-001", id.value)
        assertEquals("project-alpha-001", id.toString())
    }

    @Test
    fun blankOrEmptyIdThrowsIllegalArgumentException() {
        assertFailsWith<IllegalArgumentException> {
            ProjectId("")
        }
        assertFailsWith<IllegalArgumentException> {
            ProjectId("   ")
        }
    }
}
