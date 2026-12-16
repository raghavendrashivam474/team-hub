package com.teamhub.presentation

import com.teamhub.application.CompareDraftResult
import com.teamhub.application.CompareDraftUseCase
import com.teamhub.application.CreateTeamResult
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.CurrentTeamResult
import com.teamhub.application.DiscardDraftUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.application.GetDraftResult
import com.teamhub.application.GetDraftUseCase
import com.teamhub.application.PurgeStaleDraftsUseCase
import com.teamhub.application.RestoreSessionResult
import com.teamhub.application.RestoreSessionUseCase
import com.teamhub.application.SaveDraftResult
import com.teamhub.application.SaveDraftUseCase
import com.teamhub.application.SaveSessionUseCase
import com.teamhub.application.TeamValidationError
import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftType
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.TeamDraftPayload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Orchestrates application state transitions, session continuity,
 * hybrid draft autosave, recovery inspection, and cleanup.
 */
class TeamHubViewModel(
    private val createTeamUseCase: CreateTeamUseCase,
    private val getCurrentTeamUseCase: GetCurrentTeamUseCase,
    private val saveSessionUseCase: SaveSessionUseCase,
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val saveDraftUseCase: SaveDraftUseCase,
    private val getDraftUseCase: GetDraftUseCase,
    private val discardDraftUseCase: DiscardDraftUseCase,
    private val compareDraftUseCase: CompareDraftUseCase,
    private val purgeStaleDraftsUseCase: PurgeStaleDraftsUseCase,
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
        // Observe autosave status and reflect on CreateTeam state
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
                                _state.value = TeamHubState.Workspace(team = team)
                            } ?: run {
                                _state.value = TeamHubState.Welcome
                            }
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
                        _state.value = TeamHubState.Workspace(sessionResult.team)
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
            saveSessionUseCase.execute(NavigationDestination.WELCOME)
            restoreInitialState()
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
                    // Clean up team creation draft upon successful commitment
                    discardDraftUseCase.discardByType(DraftType.TEAM_CREATION)
                    currentDraftId = null
                    autosaveCoordinator.reset()

                    // Save session pointing to workspace
                    saveSessionUseCase.execute(
                        destination = NavigationDestination.WORKSPACE,
                        activeTeamId = outcome.team.id,
                    )
                    _state.value = TeamHubState.Workspace(outcome.team)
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

    private fun updateCurrentDraftIdInState(id: DraftId) {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        if (current.draftId != id) {
            _state.value = current.copy(draftId = id)
        }
    }
}