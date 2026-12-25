package com.teamhub.presentation

import com.teamhub.application.ArchiveProjectResult
import com.teamhub.application.ArchiveProjectUseCase
import com.teamhub.application.CompareDraftResult
import com.teamhub.application.CompareDraftUseCase
import com.teamhub.application.CreateProjectResult
import com.teamhub.application.CreateProjectUseCase
import com.teamhub.application.CreateTeamResult
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.CurrentTeamResult
import com.teamhub.application.DiscardDraftUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.application.GetDraftResult
import com.teamhub.application.GetDraftUseCase
import com.teamhub.application.GetProjectByIdResult
import com.teamhub.application.GetProjectByIdUseCase
import com.teamhub.application.GetTeamByIdResult
import com.teamhub.application.GetTeamByIdUseCase
import com.teamhub.application.ListProjectsResult
import com.teamhub.application.ListProjectsUseCase
import com.teamhub.application.ListTeamsResult
import com.teamhub.application.ListTeamsUseCase
import com.teamhub.application.ProjectValidationError
import com.teamhub.application.PurgeStaleDraftsUseCase
import com.teamhub.application.RestoreProjectResult
import com.teamhub.application.RestoreProjectUseCase
import com.teamhub.application.RestoreSessionResult
import com.teamhub.application.RestoreSessionUseCase
import com.teamhub.application.SaveDraftResult
import com.teamhub.application.SaveDraftUseCase
import com.teamhub.application.SaveSessionUseCase
import com.teamhub.application.SwitchActiveTeamResult
import com.teamhub.application.SwitchActiveTeamUseCase
import com.teamhub.application.TeamValidationError
import com.teamhub.application.UpdateProjectResult
import com.teamhub.application.UpdateProjectUseCase
import com.teamhub.application.UpdateTeamResult
import com.teamhub.application.UpdateTeamUseCase
import com.teamhub.application.CreateKnowledgeEntryResult
import com.teamhub.application.CreateKnowledgeEntryUseCase
import com.teamhub.application.DeleteKnowledgeEntryResult
import com.teamhub.application.DeleteKnowledgeEntryUseCase
import com.teamhub.application.GetKnowledgeEntriesResult
import com.teamhub.application.GetKnowledgeEntriesUseCase
import com.teamhub.application.GetKnowledgeEntryByIdResult
import com.teamhub.application.GetKnowledgeEntryByIdUseCase
import com.teamhub.application.KnowledgeValidationError
import com.teamhub.application.UpdateKnowledgeEntryResult
import com.teamhub.application.UpdateKnowledgeEntryUseCase
import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftType
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDraftPayload
import com.teamhub.domain.TeamId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Orchestrates application state transitions, multi-team workspace switching,
 * session continuity, hybrid draft autosave, recovery inspection, team identity editing,
 * and team-scoped project lifecycle management.
 */
class TeamHubViewModel(
    private val createTeamUseCase: CreateTeamUseCase,
    private val getCurrentTeamUseCase: GetCurrentTeamUseCase,
    private val listTeamsUseCase: ListTeamsUseCase,
    private val getTeamByIdUseCase: GetTeamByIdUseCase,
    private val updateTeamUseCase: UpdateTeamUseCase,
    private val switchActiveTeamUseCase: SwitchActiveTeamUseCase,
    private val saveSessionUseCase: SaveSessionUseCase,
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val saveDraftUseCase: SaveDraftUseCase,
    private val getDraftUseCase: GetDraftUseCase,
    private val discardDraftUseCase: DiscardDraftUseCase,
    private val compareDraftUseCase: CompareDraftUseCase,
    private val purgeStaleDraftsUseCase: PurgeStaleDraftsUseCase,
    // TH-03 Projects Domain Use Cases
    private val createProjectUseCase: CreateProjectUseCase,
    private val listProjectsUseCase: ListProjectsUseCase,
    private val getProjectByIdUseCase: GetProjectByIdUseCase,
    private val updateProjectUseCase: UpdateProjectUseCase,
    private val archiveProjectUseCase: ArchiveProjectUseCase,
    private val restoreProjectUseCase: RestoreProjectUseCase,
    // TH-04 Knowledge Domain Use Cases
    private val createKnowledgeEntryUseCase: CreateKnowledgeEntryUseCase,
    private val getKnowledgeEntriesUseCase: GetKnowledgeEntriesUseCase,
    private val getKnowledgeEntryByIdUseCase: GetKnowledgeEntryByIdUseCase,
    private val updateKnowledgeEntryUseCase: UpdateKnowledgeEntryUseCase,
    private val deleteKnowledgeEntryUseCase: DeleteKnowledgeEntryUseCase,
    private val scope: CoroutineScope,
    autosaveDebounceMillis: Long = 800L,
    autosavePeriodicMillis: Long = 30_000L,
) {
    private val _state = MutableStateFlow<TeamHubState>(TeamHubState.Loading)
    val state: StateFlow<TeamHubState> = _state.asStateFlow()

    private var currentDraftId: DraftId? = null

    val autosaveCoordinator = AutosaveCoordinator<TeamDraftPayload>(
        scope = scope,
        debounceDelayMillis = autosaveDebounceMillis,
        periodicIntervalMillis = autosavePeriodicMillis,
        onPersist = { payload ->
            if (payload.name.isBlank() && payload.description.isBlank()) {
                Result.success(System.currentTimeMillis())
            } else {
                when (val outcome = saveDraftUseCase.execute(
                    draftId = currentDraftId,
                    type = DraftType.TEAM_CREATION,
                    payloadJson = payload.toJson(),
                )) {
                    is SaveDraftResult.Success -> {
                        currentDraftId = outcome.draft.id
                        updateCurrentDraftIdInState(outcome.draft.id)
                        Result.success(outcome.draft.metadata.updatedAtEpochMillis)
                    }
                    is SaveDraftResult.PersistenceError -> Result.failure(RuntimeException(outcome.cause))
                    is SaveDraftResult.ValidationError -> Result.failure(IllegalArgumentException(outcome.message))
                }
            }
        },
    )

    init {
        scope.launch {
            autosaveCoordinator.status.collect { status ->
                val current = _state.value as? TeamHubState.CreateTeam ?: return@collect
                _state.value = current.copy(saveStatus = status)
            }
        }
        restoreInitialState()
    }

    fun restoreInitialState() {
        scope.launch {
            _state.value = TeamHubState.Loading
            when (val sessionResult = restoreSessionUseCase.execute()) {
                is RestoreSessionResult.Restored -> {
                    when (sessionResult.destination) {
                        NavigationDestination.WORKSPACE -> {
                            sessionResult.team?.let { team ->
                                loadWorkspace(team)
                            } ?: run {
                                loadTeamSelection()
                            }
                        }
                        NavigationDestination.TEAM_SELECTION -> {
                            loadTeamSelection(activeTeamId = sessionResult.team?.id)
                        }
                        NavigationDestination.CREATE_TEAM -> {
                            loadCreateTeamWithDraftRecovery()
                        }
                        NavigationDestination.WELCOME -> {
                            _state.value = TeamHubState.Welcome
                        }
                    }
                }
                is RestoreSessionResult.Fallback -> {
                    if (sessionResult.destination == NavigationDestination.WORKSPACE && sessionResult.team != null) {
                        loadWorkspace(sessionResult.team)
                    } else if (sessionResult.destination == NavigationDestination.TEAM_SELECTION) {
                        loadTeamSelection()
                    } else {
                        _state.value = TeamHubState.Welcome
                    }
                }
                is RestoreSessionResult.FirstLaunch -> {
                    _state.value = TeamHubState.Welcome
                }
                is RestoreSessionResult.Error -> {
                    _state.value = TeamHubState.Error(sessionResult.cause)
                }
            }
        }
    }

    private suspend fun loadWorkspace(team: Team) {
        val allTeams = when (val listResult = listTeamsUseCase.execute()) {
            is ListTeamsResult.Success -> listResult.teams
            is ListTeamsResult.PersistenceError -> listOf(team)
        }

        val projectsResult = listProjectsUseCase.execute(ProjectStatus.ACTIVE)
        val initialProjects = if (projectsResult is ListProjectsResult.Success) {
            projectsResult.projects
        } else {
            emptyList()
        }

        _state.value = TeamHubState.Workspace(
            team = team,
            availableTeams = allTeams,
            workspaceRoute = WorkspaceRoute.Home,
            projects = initialProjects,
            projectFilterStatus = ProjectStatus.ACTIVE,
        )
    }

    fun openTeamSelection() {
        scope.launch {
            saveSessionUseCase.execute(NavigationDestination.TEAM_SELECTION)
            loadTeamSelection()
        }
    }

    private suspend fun loadTeamSelection(activeTeamId: TeamId? = null) {
        when (val outcome = listTeamsUseCase.execute()) {
            is ListTeamsResult.Success -> {
                if (outcome.teams.isEmpty()) {
                    _state.value = TeamHubState.Welcome
                } else {
                    _state.value = TeamHubState.TeamSelection(
                        teams = outcome.teams,
                        activeTeamId = activeTeamId ?: outcome.teams.firstOrNull()?.id,
                    )
                }
            }
            is ListTeamsResult.PersistenceError -> {
                _state.value = TeamHubState.Error(outcome.cause)
            }
        }
    }

    fun selectTeam(teamId: TeamId) {
        scope.launch {
            when (val outcome = switchActiveTeamUseCase.execute(teamId)) {
                is SwitchActiveTeamResult.Success -> {
                    loadWorkspace(outcome.team)
                }
                is SwitchActiveTeamResult.TeamNotFound -> {
                    loadTeamSelection()
                }
                is SwitchActiveTeamResult.PersistenceError -> {
                    _state.value = TeamHubState.Error(outcome.cause)
                }
            }
        }
    }

    fun openCreateTeam() {
        scope.launch {
            saveSessionUseCase.execute(NavigationDestination.CREATE_TEAM)
            loadCreateTeamWithDraftRecovery()
        }
    }

    private suspend fun loadCreateTeamWithDraftRecovery() {
        val existingDraft = when (val draftOutcome = getDraftUseCase.getLatestByType(DraftType.TEAM_CREATION)) {
            is GetDraftResult.Found -> draftOutcome.draft
            else -> null
        }

        if (existingDraft != null) {
            val payload = TeamDraftPayload.fromJson(existingDraft.payloadJson)
            currentDraftId = existingDraft.id
            autosaveCoordinator.reset(payload)
            _state.value = TeamHubState.CreateTeam(
                draftId = existingDraft.id,
                nameInput = payload.name,
                descriptionInput = payload.description,
                recoveredDraft = existingDraft,
                showRecoveryBanner = true,
                saveStatus = SaveStatus.Saved(existingDraft.metadata.updatedAtEpochMillis),
            )
        } else {
            currentDraftId = null
            autosaveCoordinator.reset(TeamDraftPayload("", ""))
            _state.value = TeamHubState.CreateTeam()
        }
    }

    fun cancelCreateTeam() {
        scope.launch {
            autosaveCoordinator.flush()
            val allTeams = when (val outcome = listTeamsUseCase.execute()) {
                is ListTeamsResult.Success -> outcome.teams
                else -> emptyList()
            }
            if (allTeams.isNotEmpty()) {
                saveSessionUseCase.execute(NavigationDestination.TEAM_SELECTION)
                loadTeamSelection()
            } else {
                saveSessionUseCase.execute(NavigationDestination.WELCOME)
                _state.value = TeamHubState.Welcome
            }
        }
    }

    fun onNameChanged(newName: String) {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        _state.value = current.copy(
            nameInput = newName,
            validationError = null,
            errorMessage = null,
        )
        autosaveCoordinator.onContentChanged(TeamDraftPayload(name = newName, description = current.descriptionInput))
    }

    fun onDescriptionChanged(newDescription: String) {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        _state.value = current.copy(
            descriptionInput = newDescription,
            errorMessage = null,
        )
        autosaveCoordinator.onContentChanged(TeamDraftPayload(name = current.nameInput, description = newDescription))
    }

    fun acceptRecoveredDraft() {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        _state.value = current.copy(showRecoveryBanner = false)
    }

    fun discardRecoveredDraft() {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        scope.launch {
            current.draftId?.let { discardDraftUseCase.discardById(it) }
            currentDraftId = null
            autosaveCoordinator.reset(TeamDraftPayload("", ""))
            _state.value = TeamHubState.CreateTeam(
                draftId = null,
                nameInput = "",
                descriptionInput = "",
                recoveredDraft = null,
                showRecoveryBanner = false,
                saveStatus = SaveStatus.Idle,
            )
        }
    }

    fun inspectDraftDifferences() {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        val draft = current.recoveredDraft ?: return
        scope.launch {
            when (val compResult = compareDraftUseCase.compareTeamCreationDraft(
                draft = draft,
                draftName = current.nameInput,
                draftDescription = current.descriptionInput,
            )) {
                is CompareDraftResult.Comparison -> {
                    _state.value = current.copy(inspectionComparison = compResult.comparison)
                }
                is CompareDraftResult.Error -> {
                    _state.value = current.copy(errorMessage = compResult.cause)
                }
            }
        }
    }

    fun dismissInspectionDialog() {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        _state.value = current.copy(inspectionComparison = null)
    }

    fun flushAutosave() {
        scope.launch {
            autosaveCoordinator.flush()
        }
    }

    fun submitCreateTeam() {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        if (current.isSubmitting) return

        if (current.nameInput.trim().isEmpty()) {
            _state.value = current.copy(
                validationError = "Team name cannot be blank."
            )
            return
        }

        _state.value = current.copy(isSubmitting = true, validationError = null, errorMessage = null)

        scope.launch {
            when (val outcome = createTeamUseCase.execute(current.nameInput, current.descriptionInput)) {
                is CreateTeamResult.Success -> {
                    discardDraftUseCase.discardByType(DraftType.TEAM_CREATION)
                    currentDraftId = null
                    autosaveCoordinator.reset()
                    saveSessionUseCase.execute(
                        destination = NavigationDestination.WORKSPACE,
                        activeTeamId = outcome.team.id,
                    )
                    loadWorkspace(outcome.team)
                }
                is CreateTeamResult.ValidationError -> {
                    val message = when (outcome.error) {
                        TeamValidationError.BLANK_TEAM_NAME -> "Team name cannot be blank."
                    }
                    _state.value = current.copy(isSubmitting = false, validationError = message)
                }
                is CreateTeamResult.PersistenceError -> {
                    _state.value = current.copy(isSubmitting = false, errorMessage = outcome.cause)
                }
            }
        }
    }

    // Team Identity Editing Operations
    fun startEditingTeam(team: Team) {
        when (val current = _state.value) {
            is TeamHubState.TeamSelection -> {
                _state.value = current.copy(
                    editingTeam = team,
                    editNameInput = team.name.value,
                    editDescriptionInput = team.description?.value ?: "",
                    editValidationError = null,
                    isEditingSubmitting = false,
                )
            }
            is TeamHubState.Workspace -> {
                _state.value = current.copy(
                    editingTeam = team,
                    editNameInput = team.name.value,
                    editDescriptionInput = team.description?.value ?: "",
                    editValidationError = null,
                    isEditingSubmitting = false,
                )
            }
            else -> Unit
        }
    }

    fun onEditNameChanged(newName: String) {
        when (val current = _state.value) {
            is TeamHubState.TeamSelection -> _state.value = current.copy(editNameInput = newName, editValidationError = null)
            is TeamHubState.Workspace -> _state.value = current.copy(editNameInput = newName, editValidationError = null)
            else -> Unit
        }
    }

    fun onEditDescriptionChanged(newDesc: String) {
        when (val current = _state.value) {
            is TeamHubState.TeamSelection -> _state.value = current.copy(editDescriptionInput = newDesc)
            is TeamHubState.Workspace -> _state.value = current.copy(editDescriptionInput = newDesc)
            else -> Unit
        }
    }

    fun dismissEditTeam() {
        when (val current = _state.value) {
            is TeamHubState.TeamSelection -> _state.value = current.copy(editingTeam = null)
            is TeamHubState.Workspace -> _state.value = current.copy(editingTeam = null)
            else -> Unit
        }
    }

    fun submitEditTeam() {
        val (editingTeam, nameInput, descInput) = when (val current = _state.value) {
            is TeamHubState.TeamSelection -> Triple(current.editingTeam, current.editNameInput, current.editDescriptionInput)
            is TeamHubState.Workspace -> Triple(current.editingTeam, current.editNameInput, current.editDescriptionInput)
            else -> Triple(null, "", "")
        } ?: return

        if (editingTeam == null) return

        if (nameInput.trim().isEmpty()) {
            when (val current = _state.value) {
                is TeamHubState.TeamSelection -> _state.value = current.copy(editValidationError = "Team name cannot be blank.")
                is TeamHubState.Workspace -> _state.value = current.copy(editValidationError = "Team name cannot be blank.")
                else -> Unit
            }
            return
        }

        setEditingSubmitting(true)
        scope.launch {
            when (val outcome = updateTeamUseCase.execute(editingTeam.id, nameInput, descInput)) {
                is UpdateTeamResult.Success -> {
                    when (val current = _state.value) {
                        is TeamHubState.Workspace -> {
                            loadWorkspace(outcome.updatedTeam)
                        }
                        is TeamHubState.TeamSelection -> {
                            loadTeamSelection(activeTeamId = current.activeTeamId)
                        }
                        else -> Unit
                    }
                }
                is UpdateTeamResult.ValidationError -> {
                    setEditingError("Team name cannot be blank.")
                }
                is UpdateTeamResult.NotFound -> {
                    setEditingError("Team not found.")
                }
                is UpdateTeamResult.PersistenceError -> {
                    setEditingError(outcome.cause)
                }
            }
        }
    }

    private fun setEditingSubmitting(submitting: Boolean) {
        when (val current = _state.value) {
            is TeamHubState.TeamSelection -> _state.value = current.copy(isEditingSubmitting = submitting)
            is TeamHubState.Workspace -> _state.value = current.copy(isEditingSubmitting = submitting)
            else -> Unit
        }
    }

    private fun setEditingError(error: String) {
        when (val current = _state.value) {
            is TeamHubState.TeamSelection -> _state.value = current.copy(isEditingSubmitting = false, editValidationError = error)
            is TeamHubState.Workspace -> _state.value = current.copy(isEditingSubmitting = false, editValidationError = error)
            else -> Unit
        }
    }

    private fun updateCurrentDraftIdInState(id: DraftId) {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        if (current.draftId != id) {
            _state.value = current.copy(draftId = id)
        }
    }

    // =========================================================================
    // TH-03 Projects Domain Presentation & Lifecycle Operations
    // =========================================================================

    fun navigateWorkspaceHome() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(workspaceRoute = WorkspaceRoute.Home)
    }

    fun navigateWorkspaceLanding() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(workspaceRoute = WorkspaceRoute.Landing)
    }

    fun openProjectDirectory() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            workspaceRoute = WorkspaceRoute.ProjectDirectory,
            isProjectsLoading = true,
        )
        refreshProjects(current.projectFilterStatus)
    }

    fun setProjectFilterStatus(status: ProjectStatus) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            projectFilterStatus = status,
            isProjectsLoading = true,
        )
        refreshProjects(status)
    }

    private fun refreshProjects(status: ProjectStatus) {
        scope.launch {
            when (val result = listProjectsUseCase.execute(status)) {
                is ListProjectsResult.Success -> {
                    val current = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = current.copy(
                        projects = result.projects,
                        projectFilterStatus = result.status,
                        isProjectsLoading = false,
                    )
                }
                else -> {
                    val current = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = current.copy(isProjectsLoading = false)
                }
            }
        }
    }

    fun openCreateProjectDialog() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            createProjectDialogOpen = true,
            createProjectNameInput = "",
            createProjectDescriptionInput = "",
            createProjectValidationError = null,
            isCreateProjectSubmitting = false,
        )
    }

    fun dismissCreateProjectDialog() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(createProjectDialogOpen = false)
    }

    fun onCreateProjectNameChanged(name: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            createProjectNameInput = name,
            createProjectValidationError = null,
        )
    }

    fun onCreateProjectDescriptionChanged(desc: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(createProjectDescriptionInput = desc)
    }

    fun submitCreateProject() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        if (current.isCreateProjectSubmitting) return

        if (current.createProjectNameInput.trim().isEmpty()) {
            _state.value = current.copy(createProjectValidationError = "Project name cannot be blank.")
            return
        }

        _state.value = current.copy(isCreateProjectSubmitting = true, createProjectValidationError = null)
        scope.launch {
            when (val outcome = createProjectUseCase.execute(
                rawName = current.createProjectNameInput,
                rawDescription = current.createProjectDescriptionInput,
            )) {
                is CreateProjectResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        createProjectDialogOpen = false,
                        isCreateProjectSubmitting = false,
                        workspaceRoute = WorkspaceRoute.ProjectOverview(outcome.project.id),
                        selectedProject = outcome.project,
                    )
                    refreshProjects(updated.projectFilterStatus)
                }
                is CreateProjectResult.ValidationError -> {
                    val msg = when (outcome.error) {
                        ProjectValidationError.BLANK_PROJECT_NAME -> "Project name cannot be blank."
                        ProjectValidationError.PROJECT_NAME_TOO_LONG -> "Project name cannot exceed 50 characters."
                        ProjectValidationError.PROJECT_DESCRIPTION_TOO_LONG -> "Description cannot exceed 500 characters."
                    }
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isCreateProjectSubmitting = false,
                        createProjectValidationError = msg,
                    )
                }
                is CreateProjectResult.PersistenceError -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isCreateProjectSubmitting = false,
                        createProjectValidationError = outcome.cause,
                    )
                }
                else -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(isCreateProjectSubmitting = false)
                }
            }
        }
    }

    fun openProjectOverview(projectId: ProjectId) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        scope.launch {
            when (val outcome = getProjectByIdUseCase.execute(projectId)) {
                is GetProjectByIdResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        selectedProject = outcome.project,
                        workspaceRoute = WorkspaceRoute.ProjectOverview(projectId),
                    )
                }
                else -> {
                    openProjectDirectory()
                }
            }
        }
    }

    fun openProjectEdit(projectId: ProjectId) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        val project = current.selectedProject ?: return
        _state.value = current.copy(
            workspaceRoute = WorkspaceRoute.ProjectEdit(projectId),
            editProjectNameInput = project.name.value,
            editProjectDescriptionInput = project.description?.value ?: "",
            editProjectValidationError = null,
            isEditProjectSubmitting = false,
        )
    }

    fun onEditProjectNameChanged(name: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            editProjectNameInput = name,
            editProjectValidationError = null,
        )
    }

    fun onEditProjectDescriptionChanged(desc: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(editProjectDescriptionInput = desc)
    }

    fun submitEditProject(projectId: ProjectId) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        if (current.isEditProjectSubmitting) return

        if (current.editProjectNameInput.trim().isEmpty()) {
            _state.value = current.copy(editProjectValidationError = "Project name cannot be blank.")
            return
        }

        _state.value = current.copy(isEditProjectSubmitting = true, editProjectValidationError = null)
        scope.launch {
            when (val outcome = updateProjectUseCase.execute(
                projectId = projectId,
                rawName = current.editProjectNameInput,
                rawDescription = current.editProjectDescriptionInput,
            )) {
                is UpdateProjectResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isEditProjectSubmitting = false,
                        selectedProject = outcome.project,
                        workspaceRoute = WorkspaceRoute.ProjectOverview(projectId),
                    )
                    refreshProjects(updated.projectFilterStatus)
                }
                is UpdateProjectResult.ValidationError -> {
                    val msg = when (outcome.error) {
                        ProjectValidationError.BLANK_PROJECT_NAME -> "Project name cannot be blank."
                        ProjectValidationError.PROJECT_NAME_TOO_LONG -> "Project name cannot exceed 50 characters."
                        ProjectValidationError.PROJECT_DESCRIPTION_TOO_LONG -> "Description cannot exceed 500 characters."
                    }
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isEditProjectSubmitting = false,
                        editProjectValidationError = msg,
                    )
                }
                else -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(isEditProjectSubmitting = false)
                }
            }
        }
    }

    fun archiveProject(projectId: ProjectId) {
        scope.launch {
            when (val outcome = archiveProjectUseCase.execute(projectId)) {
                is ArchiveProjectResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        selectedProject = outcome.project,
                    )
                    refreshProjects(updated.projectFilterStatus)
                }
                else -> Unit
            }
        }
    }

    fun restoreProject(projectId: ProjectId) {
        scope.launch {
            when (val outcome = restoreProjectUseCase.execute(projectId)) {
                is RestoreProjectResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        selectedProject = outcome.project,
                    )
                    refreshProjects(updated.projectFilterStatus)
                }
                else -> Unit
            }
        }
    }

    // =========================================================================
    // TH-04 Team Knowledge & Continuity Handlers
    // =========================================================================

    fun openKnowledgeDirectory() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            workspaceRoute = WorkspaceRoute.KnowledgeDirectory,
            selectedKnowledgeEntry = null,
            createKnowledgeDialogOpen = false,
            deleteKnowledgeConfirmationTarget = null,
        )
        refreshKnowledgeEntries(current.knowledgeSearchQuery, current.knowledgeCategoryFilter)
    }

    fun openKnowledgeEntryView(entryId: KnowledgeEntryId) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        scope.launch {
            when (val result = getKnowledgeEntryByIdUseCase.execute(entryId)) {
                is GetKnowledgeEntryByIdResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        selectedKnowledgeEntry = result.entry,
                        workspaceRoute = WorkspaceRoute.KnowledgeEntryView(entryId),
                    )
                }
                else -> {
                    openKnowledgeDirectory()
                }
            }
        }
    }

    fun openKnowledgeEntryEdit(entryId: KnowledgeEntryId) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        scope.launch {
            when (val result = getKnowledgeEntryByIdUseCase.execute(entryId)) {
                is GetKnowledgeEntryByIdResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        selectedKnowledgeEntry = result.entry,
                        editKnowledgeTitleInput = result.entry.title.value,
                        editKnowledgeContentInput = result.entry.content.value,
                        editKnowledgeCategoryInput = result.entry.category,
                        editKnowledgeValidationError = null,
                        isEditKnowledgeSubmitting = false,
                        workspaceRoute = WorkspaceRoute.KnowledgeEntryEdit(entryId),
                    )
                }
                else -> {
                    openKnowledgeDirectory()
                }
            }
        }
    }

    fun setKnowledgeSearchQuery(query: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(knowledgeSearchQuery = query)
        refreshKnowledgeEntries(query = query, category = current.knowledgeCategoryFilter)
    }

    fun setKnowledgeCategoryFilter(category: KnowledgeCategory?) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(knowledgeCategoryFilter = category)
        refreshKnowledgeEntries(query = current.knowledgeSearchQuery, category = category)
    }

    fun openCreateKnowledgeDialog() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            createKnowledgeDialogOpen = true,
            createKnowledgeTitleInput = "",
            createKnowledgeContentInput = "",
            createKnowledgeCategoryInput = current.knowledgeCategoryFilter,
            createKnowledgeValidationError = null,
            isCreateKnowledgeSubmitting = false,
        )
    }

    fun dismissCreateKnowledgeDialog() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(createKnowledgeDialogOpen = false)
    }

    fun updateCreateKnowledgeTitle(title: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            createKnowledgeTitleInput = title,
            createKnowledgeValidationError = null,
        )
    }

    fun updateCreateKnowledgeContent(content: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            createKnowledgeContentInput = content,
            createKnowledgeValidationError = null,
        )
    }

    fun updateCreateKnowledgeCategory(category: KnowledgeCategory?) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(createKnowledgeCategoryInput = category)
    }

    fun submitCreateKnowledgeEntry() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        if (current.isCreateKnowledgeSubmitting) return

        if (current.createKnowledgeTitleInput.trim().isEmpty()) {
            _state.value = current.copy(createKnowledgeValidationError = "Title cannot be blank.")
            return
        }
        if (current.createKnowledgeContentInput.trim().isEmpty()) {
            _state.value = current.copy(createKnowledgeValidationError = "Content cannot be blank.")
            return
        }

        _state.value = current.copy(isCreateKnowledgeSubmitting = true, createKnowledgeValidationError = null)
        scope.launch {
            when (val outcome = createKnowledgeEntryUseCase.execute(
                rawTitle = current.createKnowledgeTitleInput,
                rawContent = current.createKnowledgeContentInput,
                category = current.createKnowledgeCategoryInput,
            )) {
                is CreateKnowledgeEntryResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        createKnowledgeDialogOpen = false,
                        isCreateKnowledgeSubmitting = false,
                        createKnowledgeTitleInput = "",
                        createKnowledgeContentInput = "",
                        selectedKnowledgeEntry = outcome.entry,
                        workspaceRoute = WorkspaceRoute.KnowledgeEntryView(outcome.entry.id),
                    )
                    refreshKnowledgeEntries(updated.knowledgeSearchQuery, updated.knowledgeCategoryFilter)
                }
                is CreateKnowledgeEntryResult.ValidationError -> {
                    val msg = when (outcome.error) {
                        KnowledgeValidationError.BLANK_TITLE -> "Title cannot be blank."
                        KnowledgeValidationError.TITLE_TOO_LONG -> "Title cannot exceed 120 characters."
                        KnowledgeValidationError.BLANK_CONTENT -> "Content cannot be blank."
                        KnowledgeValidationError.CONTENT_TOO_LONG -> "Content cannot exceed 20,000 characters."
                    }
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isCreateKnowledgeSubmitting = false,
                        createKnowledgeValidationError = msg,
                    )
                }
                else -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isCreateKnowledgeSubmitting = false,
                        createKnowledgeValidationError = "Failed to save entry.",
                    )
                }
            }
        }
    }

    fun updateEditKnowledgeTitle(title: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            editKnowledgeTitleInput = title,
            editKnowledgeValidationError = null,
        )
    }

    fun updateEditKnowledgeContent(content: String) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(
            editKnowledgeContentInput = content,
            editKnowledgeValidationError = null,
        )
    }

    fun updateEditKnowledgeCategory(category: KnowledgeCategory?) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(editKnowledgeCategoryInput = category)
    }

    fun submitEditKnowledgeEntry(entryId: KnowledgeEntryId) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        if (current.isEditKnowledgeSubmitting) return

        if (current.editKnowledgeTitleInput.trim().isEmpty()) {
            _state.value = current.copy(editKnowledgeValidationError = "Title cannot be blank.")
            return
        }
        if (current.editKnowledgeContentInput.trim().isEmpty()) {
            _state.value = current.copy(editKnowledgeValidationError = "Content cannot be blank.")
            return
        }

        _state.value = current.copy(isEditKnowledgeSubmitting = true, editKnowledgeValidationError = null)
        scope.launch {
            when (val outcome = updateKnowledgeEntryUseCase.execute(
                entryId = entryId,
                rawTitle = current.editKnowledgeTitleInput,
                rawContent = current.editKnowledgeContentInput,
                category = current.editKnowledgeCategoryInput,
            )) {
                is UpdateKnowledgeEntryResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isEditKnowledgeSubmitting = false,
                        selectedKnowledgeEntry = outcome.entry,
                        workspaceRoute = WorkspaceRoute.KnowledgeEntryView(entryId),
                    )
                    refreshKnowledgeEntries(updated.knowledgeSearchQuery, updated.knowledgeCategoryFilter)
                }
                is UpdateKnowledgeEntryResult.ValidationError -> {
                    val msg = when (outcome.error) {
                        KnowledgeValidationError.BLANK_TITLE -> "Title cannot be blank."
                        KnowledgeValidationError.TITLE_TOO_LONG -> "Title cannot exceed 120 characters."
                        KnowledgeValidationError.BLANK_CONTENT -> "Content cannot be blank."
                        KnowledgeValidationError.CONTENT_TOO_LONG -> "Content cannot exceed 20,000 characters."
                    }
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isEditKnowledgeSubmitting = false,
                        editKnowledgeValidationError = msg,
                    )
                }
                else -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        isEditKnowledgeSubmitting = false,
                        editKnowledgeValidationError = "Failed to update entry.",
                    )
                }
            }
        }
    }

    fun confirmDeleteKnowledgeEntry(entry: KnowledgeEntry) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(deleteKnowledgeConfirmationTarget = entry)
    }

    fun dismissDeleteKnowledgeDialog() {
        val current = _state.value as? TeamHubState.Workspace ?: return
        _state.value = current.copy(deleteKnowledgeConfirmationTarget = null)
    }

    fun submitDeleteKnowledgeEntry(entryId: KnowledgeEntryId) {
        val current = _state.value as? TeamHubState.Workspace ?: return
        if (current.isDeleteKnowledgeSubmitting) return

        _state.value = current.copy(isDeleteKnowledgeSubmitting = true)
        scope.launch {
            when (deleteKnowledgeEntryUseCase.execute(entryId)) {
                is DeleteKnowledgeEntryResult.Success -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        deleteKnowledgeConfirmationTarget = null,
                        isDeleteKnowledgeSubmitting = false,
                        selectedKnowledgeEntry = null,
                        workspaceRoute = WorkspaceRoute.KnowledgeDirectory,
                    )
                    refreshKnowledgeEntries(updated.knowledgeSearchQuery, updated.knowledgeCategoryFilter)
                }
                else -> {
                    val updated = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = updated.copy(
                        deleteKnowledgeConfirmationTarget = null,
                        isDeleteKnowledgeSubmitting = false,
                    )
                }
            }
        }
    }

    private fun refreshKnowledgeEntries(query: String? = null, category: KnowledgeCategory? = null) {
        scope.launch {
            when (val outcome = getKnowledgeEntriesUseCase.execute(query = query, category = category)) {
                is GetKnowledgeEntriesResult.Success -> {
                    val current = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = current.copy(
                        knowledgeEntries = outcome.entries,
                        isKnowledgeLoading = false,
                    )
                }
                else -> {
                    val current = _state.value as? TeamHubState.Workspace ?: return@launch
                    _state.value = current.copy(isKnowledgeLoading = false)
                }
            }
        }
    }
}
