package com.teamhub.domain

/**
 * Pure domain representation of the user's active session context.
 *
 * Invariants:
 * - [updatedAtEpochMillis] must not be negative.
 * - [lastDestination] specifies the active screen route.
 * - [activeTeamId] optionally links to the active team workspace.
 */
data class SessionState(
    val activeTeamId: TeamId?,
    val lastDestination: NavigationDestination,
    val screenContextJson: String? = null,
    val updatedAtEpochMillis: Long,
) {
    init {
        require(updatedAtEpochMillis >= 0) {
            "Session update timestamp must not be negative."
        }
    }

    /**
     * Creates a refreshed session pointing to a new destination.
     */
    fun withDestination(
        destination: NavigationDestination,
        nowEpochMillis: Long,
        screenContext: String? = null,
    ): SessionState = copy(
        lastDestination = destination,
        screenContextJson = screenContext,
        updatedAtEpochMillis = nowEpochMillis,
    )

    /**
     * Creates a refreshed session pointing to an active team workspace.
     */
    fun withActiveTeam(
        teamId: TeamId,
        nowEpochMillis: Long,
    ): SessionState = copy(
        activeTeamId = teamId,
        lastDestination = NavigationDestination.WORKSPACE,
        updatedAtEpochMillis = nowEpochMillis,
    )

    companion object {
        /**
         * Safe initial default session for clean first launches.
         */
        fun defaultInitial(nowEpochMillis: Long): SessionState = SessionState(
            activeTeamId = null,
            lastDestination = NavigationDestination.WELCOME,
            screenContextJson = null,
            updatedAtEpochMillis = nowEpochMillis,
        )
    }
}