package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TeamDescriptionTest {

    @Test
    fun nullInputNormalizesToNull() {
        assertNull(TeamDescription.fromNullable(null))
    }

    @Test
    fun blankInputNormalizesToNull() {
        assertNull(TeamDescription.fromNullable(""))
    }

    @Test
    fun whitespaceOnlyInputNormalizesToNull() {
        assertNull(TeamDescription.fromNullable("   "))
    }

    @Test
    fun leadingAndTrailingWhitespaceIsNormalized() {
        val description = TeamDescription.fromNullable("  Builders of enduring systems.  ")
        assertNotNull(description)
        assertEquals("Builders of enduring systems.", description.value)
    }

    @Test
    fun validDescriptionIsPreserved() {
        val description = TeamDescription.fromNullable("Builders of enduring systems.")
        assertNotNull(description)
        assertEquals("Builders of enduring systems.", description.value)
    }
}