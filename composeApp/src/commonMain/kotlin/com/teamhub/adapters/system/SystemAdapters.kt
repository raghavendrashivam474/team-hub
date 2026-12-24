package com.teamhub.adapters.system

import com.teamhub.domain.DraftId
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.ProjectId
import com.teamhub.domain.TeamId
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.TimeProvider
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Generates unique Team, Draft, Project, and KnowledgeEntry IDs using Kotlin Multiplatform UUID.
 */
class UuidIdGenerator : IdGenerator {
    @OptIn(ExperimentalUuidApi::class)
    override fun newTeamId(): TeamId = TeamId("team-${Uuid.random()}")

    @OptIn(ExperimentalUuidApi::class)
    override fun newDraftId(): DraftId = DraftId("draft-${Uuid.random()}")

    @OptIn(ExperimentalUuidApi::class)
    override fun newProjectId(): ProjectId = ProjectId("project-${Uuid.random()}")

    @OptIn(ExperimentalUuidApi::class)
    override fun newKnowledgeEntryId(): KnowledgeEntryId = KnowledgeEntryId("knowledge-${Uuid.random()}")
}

/** Retain backward-compatible alias */
typealias UuidTeamIdGenerator = UuidIdGenerator

/**
 * Supplies wall-clock epoch milliseconds from the host platform.
 */
class SystemTimeProvider : TimeProvider {
    override fun nowEpochMillis(): Long = System.currentTimeMillis()
}
