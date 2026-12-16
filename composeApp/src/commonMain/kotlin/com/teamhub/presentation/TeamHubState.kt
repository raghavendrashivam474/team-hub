package com.teamhub.presentation

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftComparison
import com.teamhub.domain.DraftId
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId

/**
 * Explicit presentation states for the Team Hub application.
 */
sealed interface TeamHubState {
    data object Loading : TeamHubState
    data object Welcome : TeamHubState

    data class CreateTeam(
        val draftId: DraftId? = null,
        val nameInput: String = "",
        val descriptionInput: String = "",
        val validationError: String? = null,
        val isSubmitting: Boolean = false,
        val errorMessage: String? = null,
        val saveStatus: SaveStatus = SaveStatus.Idle,
        val recoveredDraft: Draft? = null,
        val showRecoveryBanner: Boolean = false,
        val inspectionComparison: DraftComparison? = null,
        val showStaleDraftsDialog: Boolean = false,
        val staleDraftCount: Int = 0,
    ) : TeamHubState

    data class TeamSelection(
        val teams: List<Team> = emptyList(),
        val activeTeamId: TeamId? = null,
        val editingTeam: Team? = null,
        val editNameInput: String = "",
        val editDescriptionInput: String = "",
        val editValidationError: String? = null,
        val isEditingSubmitting: Boolean = false,
        val errorMessage: String? = null,
    ) : TeamHubState

    data class Workspace(
        val team: Team,
        val availableTeams: List<Team> = emptyList(),
        val activeDraft: Draft? = null,
        val showRecoveryBanner: Boolean = false,
        val inspectionComparison: DraftComparison? = null,
        val editingTeam: Team? = null,
        val editNameInput: String = "",
        val editDescriptionInput: String = "",
        val editValidationError: String? = null,
        val isEditingSubmitting: Boolean = false,
    ) : TeamHubState

    data class Error(val message: String) : TeamHubState
}
