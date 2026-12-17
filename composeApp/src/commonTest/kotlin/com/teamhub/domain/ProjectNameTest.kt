package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProjectNameTest {

    @Test
    fun normalizesSurroundingWhitespace() {
        val name = ProjectName.from("  Telemetry Redesign  ")
        assertEquals("Telemetry Redesign", name?.value)
    }

    @Test
    fun rejectsBlankOrEmptyInputs() {
        assertNull(ProjectName.from(""))
        assertNull(ProjectName.from("   \t\n  "))
    }

    @Test
    fun acceptsValidSingleCharacterName() {
        val name = ProjectName.from("X")
        assertEquals("X", name?.value)
    }

    @Test
    fun acceptsExact50CharacterName() {
        val raw = "A".repeat(50)
        val name = ProjectName.from(raw)
        assertEquals(50, name?.value?.length)
    }

    @Test
    fun rejectsNamesExceeding50Characters() {
        val raw = "B".repeat(51)
        assertNull(ProjectName.from(raw))
    }
}
