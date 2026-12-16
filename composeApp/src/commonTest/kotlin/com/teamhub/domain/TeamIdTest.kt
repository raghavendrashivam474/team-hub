package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TeamIdTest {

    @Test
    fun retainsItsValue() {
        val id = TeamId("team-001")
        assertEquals("team-001", id.value)
        assertEquals("team-001", id.toString())
    }

    @Test
    fun rejectsBlankValues() {
        assertFailsWith<IllegalArgumentException> { TeamId("") }
        assertFailsWith<IllegalArgumentException> { TeamId("   ") }
    }
}