package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProjectStatusTest {

    @Test
    fun parsesFromStringCaseInsensitively() {
        assertEquals(ProjectStatus.ACTIVE, ProjectStatus.fromString("ACTIVE"))
        assertEquals(ProjectStatus.ACTIVE, ProjectStatus.fromString("active"))
        assertEquals(ProjectStatus.ARCHIVED, ProjectStatus.fromString("ARCHIVED"))
        assertEquals(ProjectStatus.ARCHIVED, ProjectStatus.fromString("archived"))
        assertNull(ProjectStatus.fromString("UNKNOWN"))
        assertNull(ProjectStatus.fromString(null))
    }

    @Test
    fun transitionMatrixEnforcesStateChange() {
        assertTrue(ProjectStatus.ACTIVE.canTransitionTo(ProjectStatus.ARCHIVED))
        assertFalse(ProjectStatus.ACTIVE.canTransitionTo(ProjectStatus.ACTIVE))

        assertTrue(ProjectStatus.ARCHIVED.canTransitionTo(ProjectStatus.ACTIVE))
        assertFalse(ProjectStatus.ARCHIVED.canTransitionTo(ProjectStatus.ARCHIVED))
    }
}
