package com.teamhub.presentation.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.presentation.WorkspaceRoute

/**
 * Team Hub Refined Application Shell per TH-03.5 Sections 4.2, 4.3, 4.4 & 4.7:
 * - Assembles Contextual Top Bar + Contextual Navigation Panel + Main Workspace
 * - Preserves panel preference across transitions
 * - Handles global Ctrl+K shortcut for Command Palette
 * - Builds and indexes available destinations for search
 */
@Composable
fun TeamHubShell(
    team: Team,
    availableTeams: List<Team>,
    workspaceRoute: WorkspaceRoute,
    projects: List<Project> = emptyList(),
    selectedProject: Project? = null,
    onSwitchTeam: (TeamId) -> Unit,
    onOpenTeamSelection: () -> Unit,
    onCreateAnotherTeam: () -> Unit,
    onStartEditTeam: (Team) -> Unit,
    onNavigateHome: () -> Unit,
    onOpenProjectDirectory: () -> Unit,
    onOpenKnowledgeDirectory: () -> Unit = {},
    onOpenCreateProjectDialog: () -> Unit,
    onOpenProjectOverview: (ProjectId) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // Remembered UI preference for navigation panel state (Section 4.4)
    var isPanelExpanded by rememberSaveable { mutableStateOf(true) }

    // Command palette open state (Section 4.7)
    var isCommandPaletteOpen by rememberSaveable { mutableStateOf(false) }

    // Build available navigation commands dynamically
    val commands = remember(team, availableTeams, projects) {
        val list = mutableListOf<NavigationCommand>()

        // 1. Workspace Core
        list.add(
            StandardNavCommand(
                id = "nav_workspace_home",
                title = "Workspace Home",
                subtitle = "Active team overview",
                category = CommandCategory.WORKSPACE,
                action = onNavigateHome,
            )
        )
        list.add(
            StandardNavCommand(
                id = "nav_project_directory",
                title = "Projects Directory",
                subtitle = "Browse all team projects",
                category = CommandCategory.WORKSPACE,
                action = onOpenProjectDirectory,
            )
        )

        list.add(
            StandardNavCommand(
                id = "nav_knowledge_directory",
                title = "Team Knowledge Base",
                subtitle = "Browse team knowledge and runbooks",
                category = CommandCategory.WORKSPACE,
                action = onOpenKnowledgeDirectory,
            )
        )
        // 2. Active Projects
        projects.forEach { project ->
            list.add(
                StandardNavCommand(
                    id = "nav_project_${project.id.value}",
                    title = project.name.value,
                    subtitle = "Project in ${team.name.value}",
                    category = CommandCategory.PROJECTS,
                    action = { onOpenProjectOverview(project.id) },
                )
            )
        }

        // 3. Team Switching
        availableTeams.forEach { avTeam ->
            if (avTeam.id != team.id) {
                list.add(
                    StandardNavCommand(
                        id = "nav_team_${avTeam.id.value}",
                        title = "Switch to: ${avTeam.name.value}",
                        subtitle = "Change active team workspace",
                        category = CommandCategory.TEAMS,
                        action = { onSwitchTeam(avTeam.id) },
                    )
                )
            }
        }

        // 4. Quick Actions
        list.add(
            StandardNavCommand(
                id = "action_create_project",
                title = "+ Create Project",
                subtitle = "Start a new project in this team",
                category = CommandCategory.ACTIONS,
                action = onOpenCreateProjectDialog,
            )
        )
        list.add(
            StandardNavCommand(
                id = "action_create_team",
                title = "+ Create Another Team",
                subtitle = "Establish a new team workspace",
                category = CommandCategory.ACTIONS,
                action = onCreateAnotherTeam,
            )
        )
        list.add(
            StandardNavCommand(
                id = "action_switch_team_screen",
                title = "Team Directory...",
                subtitle = "View and manage all teams",
                category = CommandCategory.TEAMS,
                action = onOpenTeamSelection,
            )
        )

        list
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.K) {
                    isCommandPaletteOpen = !isCommandPaletteOpen
                    true
                } else false
            },
    ) {
        // Contextual Top Bar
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
            onOpenCommandPalette = { isCommandPaletteOpen = true },
            onNavigateHome = onNavigateHome,
            onOpenProjectDirectory = onOpenProjectDirectory,
        )

        // Workspace Main Row
        Row(modifier = Modifier.fillMaxSize()) {
            ContextualNavPanel(
                isExpanded = isPanelExpanded,
                workspaceRoute = workspaceRoute,
                selectedProject = selectedProject,
                onNavigateHome = onNavigateHome,
                onOpenProjectDirectory = onOpenProjectDirectory,
                onOpenKnowledgeDirectory = onOpenKnowledgeDirectory,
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

        // Global Navigation Command Palette Dialog
        CommandPaletteDialog(
            isOpen = isCommandPaletteOpen,
            commands = commands,
            onDismissRequest = { isCommandPaletteOpen = false },
        )
    }
}