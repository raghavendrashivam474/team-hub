package com.teamhub.presentation.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.teamhub.domain.Project
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.presentation.WorkspaceRoute

/**
 * Team Hub Refined Application Shell per TH-03.5 Section 4.2 & 4.3:
 * Assembles Contextual Top Bar + Contextual Navigation Panel + Main Workspace.
 * Preserves panel preference across team and project transitions.
 */
@Composable
fun TeamHubShell(
    team: Team,
    availableTeams: List<Team>,
    workspaceRoute: WorkspaceRoute,
    selectedProject: Project?,
    onSwitchTeam: (TeamId) -> Unit,
    onOpenTeamSelection: () -> Unit,
    onCreateAnotherTeam: () -> Unit,
    onStartEditTeam: (Team) -> Unit,
    onNavigateHome: () -> Unit,
    onOpenProjectDirectory: () -> Unit,
    onOpenCreateProjectDialog: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // Remembered UI preference for navigation panel state (per Section 4.4)
    var isPanelExpanded by rememberSaveable { mutableStateOf(true) }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Bar
        ContextualTopBar(
            team = team,
            availableTeams = availableTeams,
            workspaceRoute = workspaceRoute,
            selectedProject = selectedProject,
            isPanelExpanded = isPanelExpanded,
            onTogglePanel = { isPanelExpanded = !isPanelExpanded },
            onSwitchTeam = onSwitchTeam,
            onOpenTeamSelection = onOpenTeamSelection,
            onCreateAnotherTeam = onCreateAnotherTeam,
            onStartEditTeam = onStartEditTeam,
            onOpenCommandPalette = onOpenCommandPalette,
            onNavigateHome = onNavigateHome,
            onOpenProjectDirectory = onOpenProjectDirectory,
        )

        // Workspace Row: Nav Panel + Content
        Row(modifier = Modifier.fillMaxSize()) {
            ContextualNavPanel(
                isExpanded = isPanelExpanded,
                workspaceRoute = workspaceRoute,
                selectedProject = selectedProject,
                onNavigateHome = onNavigateHome,
                onOpenProjectDirectory = onOpenProjectDirectory,
                onOpenCreateProjectDialog = onOpenCreateProjectDialog,
            )

            VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                content()
            }
        }
    }
}