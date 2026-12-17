package com.teamhub.presentation

import com.teamhub.domain.ProjectId

/**
 * Nested navigation routes within an active team's Workspace.
 * Preserves the architectural distinction between Minimal Home and Workspace Landing
 * without mutating the top-level NavigationDestination enum.
 */
sealed interface WorkspaceRoute {
    /** Minimal Home Screen showing workspace summary and domain cards. */
    data object Home : WorkspaceRoute

    /** Workspace Landing: Active domain details and quick workspace actions. */
    data object Landing : WorkspaceRoute

    /** Project Directory: Scoped list of active or archived projects. */
    data object ProjectDirectory : WorkspaceRoute

    /** Project Overview: Single project details, status, timestamps, and actions. */
    data class ProjectOverview(val projectId: ProjectId) : WorkspaceRoute

    /** Project Edit: Editing project name and description. */
    data class ProjectEdit(val projectId: ProjectId) : WorkspaceRoute
}
