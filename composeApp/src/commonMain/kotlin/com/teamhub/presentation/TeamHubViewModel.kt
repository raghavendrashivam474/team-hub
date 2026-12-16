package com.teamhub.presentation

import com.teamhub.application.CreateTeamResult
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.CurrentTeamResult
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.application.TeamValidationError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Orchestrates application state transitions for the presentation layer.
 * Decouples Compose UI completely from application use cases and repositories.
 */
class TeamHubViewModel(
    private val createTeamUseCase: CreateTeamUseCase,
    private val getCurrentTeamUseCase: GetCurrentTeamUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<TeamHubState>(TeamHubState.Loading)
    val state: StateFlow<TeamHubState> = _state.asStateFlow()

    init {
        restoreInitialState()
    }

    fun restoreInitialState() {
        scope.launch {
            _state.value = TeamHubState.Loading
            when (val result = getCurrentTeamUseCase.execute()) {
                is CurrentTeamResult.Found -> {
                    _state.value = TeamHubState.Workspace(result.team)
                }
                is CurrentTeamResult.NoTeam -> {
                    _state.value = TeamHubState.Welcome
                }
                is CurrentTeamResult.Unavailable -> {
                    _state.value = TeamHubState.Error(result.cause)
                }
            }
        }
    }

    fun openCreateTeam() {
        _state.value = TeamHubState.CreateTeam()
    }

    fun cancelCreateTeam() {
        restoreInitialState()
    }

    fun onNameChanged(newName: String) {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        _state.value = current.copy(
            nameInput = newName,
            validationError = null,
            errorMessage = null,
        )
    }

    fun onDescriptionChanged(newDescription: String) {
        val current = _state.value as? TeamHubState.CreateTeam ?: return
        _state.value = current.copy(
            descriptionInput = newDescription,
            errorMessage = null,
        )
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
}