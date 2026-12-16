package com.teamhub.domain

/**
 * Meaningful top-level application navigation destinations.
 *
 * Represents the high-level screen context that can be durably restored
 * across application restarts.
 */
enum class NavigationDestination {
    WELCOME,
    CREATE_TEAM,
    TEAM_SELECTION,
    WORKSPACE;

    companion object {
        fun fromString(raw: String?): NavigationDestination? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}
