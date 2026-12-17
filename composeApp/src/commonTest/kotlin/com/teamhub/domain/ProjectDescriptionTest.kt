package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProjectDescriptionTest {

    @Test
    fun normalizesNullOrBlankInputToNull() {
        assertNull(ProjectDescription.fromNullable(null))
        assertNull(ProjectDescription.fromNullable(""))
        assertNull(ProjectDescription.fromNullable("   \n\t  "))
    }

    @Test
    fun trimsValidDescription() {
        val desc = ProjectDescription.fromNullable("   Core systems architecture.   ")
        assertEquals("Core systems architecture.", desc?.value)
    }

    @Test
    fun acceptsExact500CharacterDescription() {
        val raw = "D".repeat(500)
        val desc = ProjectDescription.fromNullable(raw)
        assertEquals(500, desc?.value?.length)
    }

    @Test
    fun rejectsDescriptionsExceeding500Characters() {
        val raw = "E".repeat(501)
        assertNull(ProjectDescription.fromNullable(raw))
    }
}
