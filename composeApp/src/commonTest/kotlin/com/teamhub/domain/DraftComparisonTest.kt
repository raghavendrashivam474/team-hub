package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DraftComparisonTest {

    @Test
    fun fieldDifferenceIdentifiesExactMatches() {
        val diff = FieldDifference(
            fieldName = "name",
            committedValue = "Aryntra",
            draftValue = "Aryntra",
        )
        assertFalse(diff.hasDifference)
    }

    @Test
    fun fieldDifferenceIdentifiesMismatches() {
        val diff = FieldDifference(
            fieldName = "description",
            committedValue = "A modular system",
            draftValue = "A capability-oriented modular system",
        )
        assertTrue(diff.hasDifference)
    }

    @Test
    fun draftComparisonReportsOverallDifferenceStatus() {
        val noDiffComparison = DraftComparison(
            draftId = DraftId("draft-1"),
            draftType = DraftType.TEAM_EDIT,
            associatedRecordId = "team-123",
            differences = listOf(
                FieldDifference("name", "Team Alpha", "Team Alpha"),
                FieldDifference("description", "A team", "A team"),
            ),
        )
        assertFalse(noDiffComparison.hasDifferences)

        val hasDiffComparison = DraftComparison(
            draftId = DraftId("draft-2"),
            draftType = DraftType.TEAM_EDIT,
            associatedRecordId = "team-123",
            differences = listOf(
                FieldDifference("name", "Team Alpha", "Team Alpha (Modified)"),
                FieldDifference("description", "A team", "A team"),
            ),
        )
        assertTrue(hasDiffComparison.hasDifferences)
        assertEquals(2, hasDiffComparison.differences.size)
    }
}