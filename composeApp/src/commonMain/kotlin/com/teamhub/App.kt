package com.teamhub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.teamhub.presentation.theme.TeamHubTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.teamhub.presentation.TeamHubState
import com.teamhub.presentation.TeamHubViewModel
import com.teamhub.presentation.screens.CreateTeamScreen
import com.teamhub.presentation.screens.TeamSelectionScreen
import com.teamhub.presentation.screens.TeamWorkspaceScreen
import com.teamhub.presentation.screens.WelcomeScreen

@Composable
fun App(viewModel: TeamHubViewModel) {
    val state by viewModel.state.collectAsState()

    TeamHubTheme {
        when (val current = state) {
            is TeamHubState.Loading -> {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is TeamHubState.Welcome -> {
                WelcomeScreen(
                    onCreateTeamClick = viewModel::openCreateTeam,
                )
            }

            is TeamHubState.CreateTeam -> {
                CreateTeamScreen(
                    state = current,
                    onNameChange = viewModel::onNameChanged,
                    onDescriptionChange = viewModel::onDescriptionChanged,
                    onSubmit = viewModel::submitCreateTeam,
                    onCancel = viewModel::cancelCreateTeam,
                    onAcceptRecovery = viewModel::acceptRecoveredDraft,
                    onDiscardRecovery = viewModel::discardRecoveredDraft,
                    onInspectDiff = viewModel::inspectDraftDifferences,
                    onCloseDiffDialog = viewModel::dismissInspectionDialog,
                )
            }

            is TeamHubState.TeamSelection -> {
                TeamSelectionScreen(
                    state = current,
                    onSelectTeam = viewModel::selectTeam,
                    onCreateTeamClick = viewModel::openCreateTeam,
                    onStartEditTeam = viewModel::startEditingTeam,
                    onEditNameChange = viewModel::onEditNameChanged,
                    onEditDescriptionChange = viewModel::onEditDescriptionChanged,
                    onSubmitEdit = viewModel::submitEditTeam,
                    onDismissEdit = viewModel::dismissEditTeam,
                )
            }

            is TeamHubState.Workspace -> {
                TeamWorkspaceScreen(
                    team = current.team,
                    availableTeams = current.availableTeams,
                    workspaceRoute = current.workspaceRoute,
                    projects = current.projects,
                    selectedProject = current.selectedProject,
                    projectFilterStatus = current.projectFilterStatus,
                    isProjectsLoading = current.isProjectsLoading,
                    createProjectDialogOpen = current.createProjectDialogOpen,
                    createProjectNameInput = current.createProjectNameInput,
                    createProjectDescriptionInput = current.createProjectDescriptionInput,
                    createProjectValidationError = current.createProjectValidationError,
                    isCreateProjectSubmitting = current.isCreateProjectSubmitting,
                    editProjectNameInput = current.editProjectNameInput,
                    editProjectDescriptionInput = current.editProjectDescriptionInput,
                    editProjectValidationError = current.editProjectValidationError,
                    isEditProjectSubmitting = current.isEditProjectSubmitting,
                    onSwitchTeam = viewModel::selectTeam,
                    onOpenTeamSelection = viewModel::openTeamSelection,
                    onCreateAnotherTeam = viewModel::openCreateTeam,
                    onStartEditTeam = viewModel::startEditingTeam,
                    editingTeam = current.editingTeam,
                    editNameInput = current.editNameInput,
                    editDescriptionInput = current.editDescriptionInput,
                    editValidationError = current.editValidationError,
                    isEditingSubmitting = current.isEditingSubmitting,
                    onEditNameChange = viewModel::onEditNameChanged,
                    onEditDescriptionChange = viewModel::onEditDescriptionChanged,
                    onSubmitEdit = viewModel::submitEditTeam,
                    onDismissEdit = viewModel::dismissEditTeam,
                    // Project Handlers
                    onNavigateHome = viewModel::navigateWorkspaceHome,
                    onOpenProjectDirectory = viewModel::openProjectDirectory,
                    onFilterProjects = viewModel::setProjectFilterStatus,
                    onOpenCreateProjectDialog = viewModel::openCreateProjectDialog,
                    onDismissCreateProjectDialog = viewModel::dismissCreateProjectDialog,
                    onCreateProjectNameChange = viewModel::onCreateProjectNameChanged,
                    onCreateProjectDescriptionChange = viewModel::onCreateProjectDescriptionChanged,
                    onSubmitCreateProject = viewModel::submitCreateProject,
                    onOpenProjectOverview = viewModel::openProjectOverview,
                    onOpenProjectEdit = viewModel::openProjectEdit,
                    onEditProjectNameChange = viewModel::onEditProjectNameChanged,
                    onEditProjectDescriptionChange = viewModel::onEditProjectDescriptionChanged,
                    onSubmitEditProject = viewModel::submitEditProject,
                    onArchiveProject = viewModel::archiveProject,
                    onRestoreProject = viewModel::restoreProject,
                    // Knowledge state (TH-04)
                    knowledgeEntries = current.knowledgeEntries,
                    selectedKnowledgeEntry = current.selectedKnowledgeEntry,
                    knowledgeSearchQuery = current.knowledgeSearchQuery,
                    knowledgeCategoryFilter = current.knowledgeCategoryFilter,
                    isKnowledgeLoading = current.isKnowledgeLoading,
                    createKnowledgeDialogOpen = current.createKnowledgeDialogOpen,
                    createKnowledgeTitleInput = current.createKnowledgeTitleInput,
                    createKnowledgeContentInput = current.createKnowledgeContentInput,
                    createKnowledgeCategoryInput = current.createKnowledgeCategoryInput,
                    createKnowledgeValidationError = current.createKnowledgeValidationError,
                    isCreateKnowledgeSubmitting = current.isCreateKnowledgeSubmitting,
                    editKnowledgeTitleInput = current.editKnowledgeTitleInput,
                    editKnowledgeContentInput = current.editKnowledgeContentInput,
                    editKnowledgeCategoryInput = current.editKnowledgeCategoryInput,
                    editKnowledgeValidationError = current.editKnowledgeValidationError,
                    isEditKnowledgeSubmitting = current.isEditKnowledgeSubmitting,
                    deleteKnowledgeConfirmationTarget = current.deleteKnowledgeConfirmationTarget,
                    isDeleteKnowledgeSubmitting = current.isDeleteKnowledgeSubmitting,
                    // Knowledge handlers (TH-04)
                    onOpenKnowledgeDirectory = viewModel::openKnowledgeDirectory,
                    onOpenKnowledgeEntryView = viewModel::openKnowledgeEntryView,
                    onOpenKnowledgeEntryEdit = viewModel::openKnowledgeEntryEdit,
                    onKnowledgeSearchQueryChange = viewModel::setKnowledgeSearchQuery,
                    onKnowledgeCategoryFilterChange = viewModel::setKnowledgeCategoryFilter,
                    onOpenCreateKnowledgeDialog = viewModel::openCreateKnowledgeDialog,
                    onDismissCreateKnowledgeDialog = viewModel::dismissCreateKnowledgeDialog,
                    onCreateKnowledgeTitleChange = viewModel::updateCreateKnowledgeTitle,
                    onCreateKnowledgeContentChange = viewModel::updateCreateKnowledgeContent,
                    onCreateKnowledgeCategoryChange = viewModel::updateCreateKnowledgeCategory,
                    onSubmitCreateKnowledge = viewModel::submitCreateKnowledgeEntry,
                    onEditKnowledgeTitleChange = viewModel::updateEditKnowledgeTitle,
                    onEditKnowledgeContentChange = viewModel::updateEditKnowledgeContent,
                    onEditKnowledgeCategoryChange = viewModel::updateEditKnowledgeCategory,
                    onSubmitEditKnowledge = viewModel::submitEditKnowledgeEntry,
                    onConfirmDeleteKnowledge = viewModel::confirmDeleteKnowledgeEntry,
                    onDismissDeleteKnowledgeDialog = viewModel::dismissDeleteKnowledgeDialog,
                    onSubmitDeleteKnowledge = viewModel::submitDeleteKnowledgeEntry,
                )
            }

            is TeamHubState.Error -> {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                text = "Unable to load Team Hub",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = current.message,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = viewModel::restoreInitialState) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}
