package com.teamhub.ports

import com.teamhub.domain.DraftId
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.ProjectId
import com.teamhub.domain.TeamId

/**
 * Port for minting unique domain and draft identities.
 */
interface IdGenerator {
    fun newTeamId(): TeamId
    fun newDraftId(): DraftId
    fun newProjectId(): ProjectId
    fun newKnowledgeEntryId(): KnowledgeEntryId
}
