package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SessionStateTest {

    @Test
    fun validSessionStateRetainsProperties() {
        val teamId = TeamId("team-test-001")
        val session = SessionState(
            activeTeamId = teamId,
            lastDestination = NavigationDestination.WORKSPACE,
            screenContextJson = """{"tab":"projects"}""",
            updatedAtEpochMillis = 1_700_000_000_000L,
        )

        assertEquals(teamId, session.activeTeamId)
        assertEquals(NavigationDestination.WORKSPACE, session.lastDestination)
        assertEquals("""{"tab":"projects"}""", session.screenContextJson)
        assertEquals(1_700_000_000_000L, session.updatedAtEpochMillis)
    }

    @Test
    fun negativeTimestampThrowsException() {
        assertFailsWith<IllegalArgumentException> {
            SessionState(
                activeTeamId = null,
                lastDestination = NavigationDestination.WELCOME,
                updatedAtEpochMillis = -1L,
            )
        }
    }

    @Test
    fun defaultInitialReturnsSafeWelcomeSession() {
        val session = SessionState.defaultInitial(1_700_000_000_000L)
        assertNull(session.activeTeamId)
        assertEquals(NavigationDestination.WELCOME, session.lastDestination)
        assertNull(session.screenContextJson)
        assertEquals(1_700_000_000_000L, session.updatedAtEpochMillis)
    }

    @Test
    fun withDestinationUpdatesRouteAndTimestamp() {
        val initial = SessionState.defaultInitial(1_000L)
        val updated = initial.withDestination(NavigationDestination.CREATE_TEAM, 2_000L)

        assertEquals(NavigationDestination.CREATE_TEAM, updated.lastDestination)
        assertEquals(2_000L, updated.updatedAtEpochMillis)
    }

    @Test
    fun withActiveTeamSetsWorkspaceAndTeamId() {
        val initial = SessionState.defaultInitial(1_000L)
        val teamId = TeamId("team-123")
        val updated = initial.withActiveTeam(teamId, 2_000L)

        assertEquals(teamId, updated.activeTeamId)
        assertEquals(NavigationDestination.WORKSPACE, updated.lastDestination)
        assertEquals(2_000L, updated.updatedAtEpochMillis)
    }
}