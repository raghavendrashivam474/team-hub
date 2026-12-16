package com.teamhub.presentation

import com.teamhub.domain.Team

/**
 * Explicit presentation states for the Team Hub application.
 */
sealed interface TeamHubState {
    data object Loading : TeamHubState

    data object Welcome : TeamHubState

    data class CreateTeam(
        val nameInput: String = "",
        val descriptionInput: String = "",
        val validationError: String? = null,
        val isSubmitting: Boolean = false,
        val errorMessage: String? = null,
    ) : TeamHubState

    data class Workspace(val team: Team) : TeamHubState

    data class Error(val message: String) : TeamHubState
}