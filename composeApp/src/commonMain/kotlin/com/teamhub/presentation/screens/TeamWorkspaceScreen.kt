package com.teamhub.presentation.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.presentation.WorkspaceRoute

data class FutureDomainBadge(val name: String, val plannedSprint: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamWorkspaceScreen(
    team: Team,
    availableTeams: List<Team> = emptyList(),
    workspaceRoute: WorkspaceRoute = WorkspaceRoute.Home,
    projects: List<Project> = emptyList(),
    selectedProject: Project? = null,
    projectFilterStatus: ProjectStatus = ProjectStatus.ACTIVE,
    isProjectsLoading: Boolean = false,
    createProjectDialogOpen: Boolean = false,
    createProjectNameInput: String = "",
    createProjectDescriptionInput: String = "",
    createProjectValidationError: String? = null,
    isCreateProjectSubmitting: Boolean = false,
    editProjectNameInput: String = "",
    editProjectDescriptionInput: String = "",
    editProjectValidationError: String? = null,
    isEditProjectSubmitting: Boolean = false,
    onSwitchTeam: (TeamId) -> Unit = {},
    onOpenTeamSelection: () -> Unit = {},
    onCreateAnotherTeam: () -> Unit = {},
    onStartEditTeam: (Team) -> Unit = {},
    editingTeam: Team? = null,
    editNameInput: String = "",
    editDescriptionInput: String = "",
    editValidationError: String? = null,
    isEditingSubmitting: Boolean = false,
    onEditNameChange: (String) -> Unit = {},
    onEditDescriptionChange: (String) -> Unit = {},
    onSubmitEdit: () -> Unit = {},
    onDismissEdit: () -> Unit = {},
    // Project Callbacks
    onNavigateHome: () -> Unit = {},
    onOpenProjectDirectory: () -> Unit = {},
    onFilterProjects: (ProjectStatus) -> Unit = {},
    onOpenCreateProjectDialog: () -> Unit = {},
    onDismissCreateProjectDialog: () -> Unit = {},
    onCreateProjectNameChange: (String) -> Unit = {},
    onCreateProjectDescriptionChange: (String) -> Unit = {},
    onSubmitCreateProject: () -> Unit = {},
    onOpenProjectOverview: (ProjectId) -> Unit = {},
    onOpenProjectEdit: (ProjectId) -> Unit = {},
    onEditProjectNameChange: (String) -> Unit = {},
    onEditProjectDescriptionChange: (String) -> Unit = {},
    onSubmitEditProject: (ProjectId) -> Unit = {},
    onArchiveProject: (ProjectId) -> Unit = {},
    onRestoreProject: (ProjectId) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var switcherExpanded by remember { mutableStateOf(false) }

    val futureDomains = listOf(
        FutureDomainBadge("Collaboration", "Future"),
        FutureDomainBadge("Knowledge", "Future"),
        FutureDomainBadge("Governance", "Future"),
        FutureDomainBadge("Finance", "Future"),
        FutureDomainBadge("Resources", "Future"),
        FutureDomainBadge("Continuity", "Future"),
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            // Responsive Top Bar Header
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "TEAM HUB",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onNavigateHome() },
                    )

                    Box {
                        OutlinedButton(
                            onClick = { switcherExpanded = true },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "${team.name.value} ▾",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        DropdownMenu(
                            expanded = switcherExpanded,
                            onDismissRequest = { switcherExpanded = false },
                        ) {
                            if (availableTeams.size > 1) {
                                availableTeams.filter { it.id != team.id }.forEach { otherTeam ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    otherTeam.name.value,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                                otherTeam.description?.let {
                                                    Text(
                                                        it.value,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            switcherExpanded = false
                                            onSwitchTeam(otherTeam.id)
                                        },
                                    )
                                }
                                HorizontalDivider()
                            }
                            DropdownMenuItem(
                                text = { Text("All Teams (${availableTeams.size})") },
                                onClick = {
                                    switcherExpanded = false
                                    onOpenTeamSelection()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("+ Create Another Team") },
                                onClick = {
                                    switcherExpanded = false
                                    onCreateAnotherTeam()
                                },
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(onClick = { onStartEditTeam(team) }) {
                        Text("Edit Team")
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "Workspace Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(20.dp))

            // Body content routed dynamically by WorkspaceRoute
            when (workspaceRoute) {
                is WorkspaceRoute.Home, is WorkspaceRoute.Landing -> {
                    // Team Identity Card
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Text(
                                text = team.name.value,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (team.description != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = team.description.value,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Team ID: ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                    Text(
                                        text = team.id.value,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Created: ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                    Text(
                                        text = "${team.createdAtEpochMillis} (Epoch ms)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Product Domains",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Manage work streams and team domains inside your persistent workspace.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = onOpenProjectDirectory) {
                            Text("Open Projects →")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Flow of Domain Cards
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // 1. Organization domain (Active)
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.width(220.dp),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Organization",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ACTIVE (TH-01 & TH-02.5)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Multi-team identity & workspace established.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }

                        // 2. Projects domain (ACTIVE in TH-03, Clickable)
                        Card(
                            onClick = onOpenProjectDirectory,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.width(220.dp),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Projects",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ACTIVE (TH-03)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Scoped initiatives, tracking & isolation.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }

                        // 3. Planned future domains
                        futureDomains.forEach { domain ->
                            Box(
                                modifier = Modifier
                                    .width(220.dp)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .padding(16.dp),
                            ) {
                                Column {
                                    Text(
                                        text = domain.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "PLANNED (${domain.plannedSprint})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Capability placeholder.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                    )
                                }
                            }
                        }
                    }
                }

                is WorkspaceRoute.ProjectDirectory -> {
                    ProjectDirectoryView(
                        projects = projects,
                        activeStatusFilter = projectFilterStatus,
                        isLoading = isProjectsLoading,
                        onFilterChange = onFilterProjects,
                        onCreateClick = onOpenCreateProjectDialog,
                        onProjectClick = onOpenProjectOverview,
                        onBackToHome = onNavigateHome,
                    )
                }

                is WorkspaceRoute.ProjectOverview -> {
                    if (selectedProject != null) {
                        ProjectOverviewView(
                            project = selectedProject,
                            onEditClick = { onOpenProjectEdit(selectedProject.id) },
                            onArchiveClick = { onArchiveProject(selectedProject.id) },
                            onRestoreClick = { onRestoreProject(selectedProject.id) },
                            onBackToDirectory = onOpenProjectDirectory,
                        )
                    } else {
                        ProjectDirectoryView(
                            projects = projects,
                            activeStatusFilter = projectFilterStatus,
                            isLoading = isProjectsLoading,
                            onFilterChange = onFilterProjects,
                            onCreateClick = onOpenCreateProjectDialog,
                            onProjectClick = onOpenProjectOverview,
                            onBackToHome = onNavigateHome,
                        )
                    }
                }

                is WorkspaceRoute.ProjectEdit -> {
                    val targetId = (workspaceRoute as WorkspaceRoute.ProjectEdit).projectId
                    ProjectEditScreen(
                        projectNameInput = editProjectNameInput,
                        projectDescriptionInput = editProjectDescriptionInput,
                        validationError = editProjectValidationError,
                        isSubmitting = isEditProjectSubmitting,
                        onNameChange = onEditProjectNameChange,
                        onDescriptionChange = onEditProjectDescriptionChange,
                        onSubmit = { onSubmitEditProject(targetId) },
                        onCancel = { onOpenProjectOverview(targetId) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Modal Dialogs
    if (editingTeam != null) {
        EditTeamDialog(
            teamName = editNameInput,
            teamDescription = editDescriptionInput,
            validationError = editValidationError,
            isSubmitting = isEditingSubmitting,
            onNameChange = onEditNameChange,
            onDescriptionChange = onEditDescriptionChange,
            onSubmit = onSubmitEdit,
            onDismiss = onDismissEdit,
        )
    }

    if (createProjectDialogOpen) {
        CreateProjectDialog(
            projectName = createProjectNameInput,
            projectDescription = createProjectDescriptionInput,
            validationError = createProjectValidationError,
            isSubmitting = isCreateProjectSubmitting,
            onNameChange = onCreateProjectNameChange,
            onDescriptionChange = onCreateProjectDescriptionChange,
            onSubmit = onSubmitCreateProject,
            onDismiss = onDismissCreateProjectDialog,
        )
    }
}
