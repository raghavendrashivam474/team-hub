package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TeamNameTest {

    @Test
    fun rejectsBlankName() {
        assertNull(TeamName.from(""))
    }

    @Test
    fun rejectsWhitespaceOnlyName() {
        assertNull(TeamName.from("   "))
        assertNull(TeamName.from(" `t`n "))
    }

    @Test
    fun normalizesLeadingAndTrailingWhitespace() {
        val name = TeamName.from("  Apollo Builders  ")
        assertNotNull(name)
        assertEquals("Apollo Builders", name.value)
    }

    @Test
    fun preservesValidNameExactly() {
        val name = TeamName.from("Apollo Builders")
        assertNotNull(name)
        assertEquals("Apollo Builders", name.value)
    }
}