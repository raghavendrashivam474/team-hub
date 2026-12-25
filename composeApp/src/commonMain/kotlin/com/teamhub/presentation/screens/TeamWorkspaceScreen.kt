package com.teamhub.presentation.screens

import androidx.compose.foundation.border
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
import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.presentation.WorkspaceRoute

private data class PlannedDomain(val name: String, val plannedSprint: String)

private val futureDomains = listOf(
    PlannedDomain("Collaboration", "Future"),
    PlannedDomain("Governance", "Future"),
    PlannedDomain("Finance", "Future"),
    PlannedDomain("Resources", "Future"),
    PlannedDomain("Continuity", "Future"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamWorkspaceScreen(
    team: Team,
    availableTeams: List<Team>,
    workspaceRoute: WorkspaceRoute,
    // Project state
    projects: List<Project>,
    selectedProject: Project?,
    projectFilterStatus: ProjectStatus,
    isProjectsLoading: Boolean,
    createProjectDialogOpen: Boolean,
    createProjectNameInput: String,
    createProjectDescriptionInput: String,
    createProjectValidationError: String?,
    isCreateProjectSubmitting: Boolean,
    editProjectNameInput: String,
    editProjectDescriptionInput: String,
    editProjectValidationError: String?,
    isEditProjectSubmitting: Boolean,
    // Knowledge state
    knowledgeEntries: List<KnowledgeEntry> = emptyList(),
    selectedKnowledgeEntry: KnowledgeEntry? = null,
    knowledgeSearchQuery: String = "",
    knowledgeCategoryFilter: KnowledgeCategory? = null,
    isKnowledgeLoading: Boolean = false,
    createKnowledgeDialogOpen: Boolean = false,
    createKnowledgeTitleInput: String = "",
    createKnowledgeContentInput: String = "",
    createKnowledgeCategoryInput: KnowledgeCategory? = null,
    createKnowledgeValidationError: String? = null,
    isCreateKnowledgeSubmitting: Boolean = false,
    editKnowledgeTitleInput: String = "",
    editKnowledgeContentInput: String = "",
    editKnowledgeCategoryInput: KnowledgeCategory? = null,
    editKnowledgeValidationError: String? = null,
    isEditKnowledgeSubmitting: Boolean = false,
    deleteKnowledgeConfirmationTarget: KnowledgeEntry? = null,
    isDeleteKnowledgeSubmitting: Boolean = false,
    // Team handlers
    onSwitchTeam: (TeamId) -> Unit,
    onOpenTeamSelection: () -> Unit,
    onCreateAnotherTeam: () -> Unit,
    onStartEditTeam: (Team) -> Unit,
    editingTeam: Team?,
    editNameInput: String,
    editDescriptionInput: String,
    editValidationError: String?,
    isEditingSubmitting: Boolean,
    onEditNameChange: (String) -> Unit,
    onEditDescriptionChange: (String) -> Unit,
    onSubmitEdit: () -> Unit,
    onDismissEdit: () -> Unit,
    // Navigation handlers
    onNavigateHome: () -> Unit,
    // Project handlers
    onOpenProjectDirectory: () -> Unit,
    onFilterProjects: (ProjectStatus) -> Unit,
    onOpenCreateProjectDialog: () -> Unit,
    onDismissCreateProjectDialog: () -> Unit,
    onCreateProjectNameChange: (String) -> Unit,
    onCreateProjectDescriptionChange: (String) -> Unit,
    onSubmitCreateProject: () -> Unit,
    onOpenProjectOverview: (ProjectId) -> Unit,
    onOpenProjectEdit: (ProjectId) -> Unit,
    onEditProjectNameChange: (String) -> Unit,
    onEditProjectDescriptionChange: (String) -> Unit,
    onSubmitEditProject: (ProjectId) -> Unit,
    onArchiveProject: (ProjectId) -> Unit,
    onRestoreProject: (ProjectId) -> Unit,
    // Knowledge handlers
    onOpenKnowledgeDirectory: () -> Unit = {},
    onOpenKnowledgeEntryView: (KnowledgeEntryId) -> Unit = {},
    onOpenKnowledgeEntryEdit: (KnowledgeEntryId) -> Unit = {},
    onKnowledgeSearchQueryChange: (String) -> Unit = {},
    onKnowledgeCategoryFilterChange: (KnowledgeCategory?) -> Unit = {},
    onOpenCreateKnowledgeDialog: () -> Unit = {},
    onDismissCreateKnowledgeDialog: () -> Unit = {},
    onCreateKnowledgeTitleChange: (String) -> Unit = {},
    onCreateKnowledgeContentChange: (String) -> Unit = {},
    onCreateKnowledgeCategoryChange: (KnowledgeCategory?) -> Unit = {},
    onSubmitCreateKnowledge: () -> Unit = {},
    onEditKnowledgeTitleChange: (String) -> Unit = {},
    onEditKnowledgeContentChange: (String) -> Unit = {},
    onEditKnowledgeCategoryChange: (KnowledgeCategory?) -> Unit = {},
    onSubmitEditKnowledge: (KnowledgeEntryId) -> Unit = {},
    onConfirmDeleteKnowledge: (KnowledgeEntry) -> Unit = {},
    onDismissDeleteKnowledgeDialog: () -> Unit = {},
    onSubmitDeleteKnowledge: (KnowledgeEntryId) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var teamMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            // Responsive Top Bar
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "TEAM HUB",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    // Team Switcher Dropdown
                    Box {
                        OutlinedButton(onClick = { teamMenuExpanded = true }) {
                            Text(
                                text = "${team.name.value} ▾",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        DropdownMenu(
                            expanded = teamMenuExpanded,
                            onDismissRequest = { teamMenuExpanded = false },
                        ) {
                            availableTeams.forEach { availableTeam ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = availableTeam.name.value,
                                            fontWeight = if (availableTeam.id == team.id) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        teamMenuExpanded = false
                                        if (availableTeam.id != team.id) {
                                            onSwitchTeam(availableTeam.id)
                                        }
                                    },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Switch Team...") },
                                onClick = {
                                    teamMenuExpanded = false
                                    onOpenTeamSelection()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("+ Create Another Team") },
                                onClick = {
                                    teamMenuExpanded = false
                                    onCreateAnotherTeam()
                                },
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = { onStartEditTeam(team) }) {
                        Text("Edit Team")
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "Workspace Active",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // Workspace Nested Route Content
            when (workspaceRoute) {
                is WorkspaceRoute.Home,
                is WorkspaceRoute.Landing -> {
                    // Team Identity Header Card (Compact & Responsive)
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = team.name.value,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (team.description != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = team.description.value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Team ID: ${team.id.value}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                                Text(
                                    text = "Created: ${team.createdAtEpochMillis} (Epoch ms)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Product Domains Header
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column {
                            Text(
                                text = "Product Domains",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Manage work streams, projects, and team knowledge inside your persistent workspace.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenKnowledgeDirectory) {
                                Text("Knowledge Base →")
                            }
                            Button(onClick = onOpenProjectDirectory) {
                                Text("Open Projects →")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Flow of Domain Cards (Adaptive Sizing)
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
                            modifier = Modifier.width(200.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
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
                            modifier = Modifier.width(200.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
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

                        // 3. Knowledge domain (ACTIVE in TH-04, Clickable)
                        Card(
                            onClick = onOpenKnowledgeDirectory,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.width(200.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Knowledge",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ACTIVE (TH-04)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Runbooks, decisions & institutional continuity.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }

                        // 4. Planned future domains
                        futureDomains.forEach { domain ->
                            Box(
                                modifier = Modifier
                                    .width(200.dp)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .padding(14.dp),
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

                // Project Routes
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

                // Knowledge Routes (TH-04)
                is WorkspaceRoute.KnowledgeDirectory -> {
                    KnowledgeDirectoryView(
                        entries = knowledgeEntries,
                        searchQuery = knowledgeSearchQuery,
                        selectedCategory = knowledgeCategoryFilter,
                        isLoading = isKnowledgeLoading,
                        onSearchQueryChange = onKnowledgeSearchQueryChange,
                        onCategoryFilterChange = onKnowledgeCategoryFilterChange,
                        onCreateClick = onOpenCreateKnowledgeDialog,
                        onEntryClick = onOpenKnowledgeEntryView,
                        onBackToHome = onNavigateHome,
                    )
                }
                is WorkspaceRoute.KnowledgeEntryView -> {
                    if (selectedKnowledgeEntry != null) {
                        KnowledgeEntryDetailView(
                            entry = selectedKnowledgeEntry,
                            onEditClick = { onOpenKnowledgeEntryEdit(selectedKnowledgeEntry.id) },
                            onDeleteClick = { onConfirmDeleteKnowledge(selectedKnowledgeEntry) },
                            onBackToDirectory = onOpenKnowledgeDirectory,
                        )
                    } else {
                        KnowledgeDirectoryView(
                            entries = knowledgeEntries,
                            searchQuery = knowledgeSearchQuery,
                            selectedCategory = knowledgeCategoryFilter,
                            isLoading = isKnowledgeLoading,
                            onSearchQueryChange = onKnowledgeSearchQueryChange,
                            onCategoryFilterChange = onKnowledgeCategoryFilterChange,
                            onCreateClick = onOpenCreateKnowledgeDialog,
                            onEntryClick = onOpenKnowledgeEntryView,
                            onBackToHome = onNavigateHome,
                        )
                    }
                }
                is WorkspaceRoute.KnowledgeEntryEdit -> {
                    val targetId = (workspaceRoute as WorkspaceRoute.KnowledgeEntryEdit).entryId
                    KnowledgeEntryEditorDialog(
                        title = editKnowledgeTitleInput,
                        dialogTitle = "Edit Knowledge Entry",
                        content = editKnowledgeContentInput,
                        selectedCategory = editKnowledgeCategoryInput,
                        validationError = editKnowledgeValidationError,
                        isSubmitting = isEditKnowledgeSubmitting,
                        onTitleChange = onEditKnowledgeTitleChange,
                        onContentChange = onEditKnowledgeContentChange,
                        onCategoryChange = onEditKnowledgeCategoryChange,
                        onSubmit = { onSubmitEditKnowledge(targetId) },
                        onDismiss = { onOpenKnowledgeEntryView(targetId) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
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

    if (createKnowledgeDialogOpen) {
        KnowledgeEntryEditorDialog(
            title = createKnowledgeTitleInput,
            dialogTitle = "Create Knowledge Entry",
            content = createKnowledgeContentInput,
            selectedCategory = createKnowledgeCategoryInput,
            validationError = createKnowledgeValidationError,
            isSubmitting = isCreateKnowledgeSubmitting,
            onTitleChange = onCreateKnowledgeTitleChange,
            onContentChange = onCreateKnowledgeContentChange,
            onCategoryChange = onCreateKnowledgeCategoryChange,
            onSubmit = onSubmitCreateKnowledge,
            onDismiss = onDismissCreateKnowledgeDialog,
        )
    }

    if (deleteKnowledgeConfirmationTarget != null) {
        DeleteKnowledgeConfirmationDialog(
            entry = deleteKnowledgeConfirmationTarget,
            isSubmitting = isDeleteKnowledgeSubmitting,
            onConfirm = { onSubmitDeleteKnowledge(deleteKnowledgeConfirmationTarget.id) },
            onDismiss = onDismissDeleteKnowledgeDialog,
        )
    }
}