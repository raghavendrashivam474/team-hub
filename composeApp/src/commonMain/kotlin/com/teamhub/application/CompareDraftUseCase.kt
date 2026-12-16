package com.teamhub.application

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftComparison
import com.teamhub.domain.FieldDifference
import com.teamhub.domain.Team
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository

sealed interface CompareDraftResult {
    data class Comparison(val comparison: DraftComparison, val committedTeam: Team?) : CompareDraftResult
    data class Error(val cause: String) : CompareDraftResult
}

class CompareDraftUseCase(
    private val teamRepository: TeamRepository,
) {
    suspend fun compareTeamCreationDraft(
        draft: Draft,
        draftName: String,
        draftDescription: String?,
    ): CompareDraftResult {
        val committedTeam = try {
            teamRepository.getTeam()
        } catch (failure: TeamPersistenceException) {
            return CompareDraftResult.Error(failure.message ?: "Failed to read committed team.")
        }

        val differences = listOf(
            FieldDifference(
                fieldName = "Team Name",
                committedValue = committedTeam?.name?.value,
                draftValue = draftName,
            ),
            FieldDifference(
                fieldName = "Team Description",
                committedValue = committedTeam?.description?.value,
                draftValue = draftDescription,
            ),
        )

        return CompareDraftResult.Comparison(
            comparison = DraftComparison(
                draftId = draft.id,
                draftType = draft.type,
                associatedRecordId = committedTeam?.id?.value,
                differences = differences,
            ),
            committedTeam = committedTeam,
        )
    }
}