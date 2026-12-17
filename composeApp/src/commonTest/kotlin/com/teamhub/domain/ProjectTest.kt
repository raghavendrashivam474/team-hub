package com.teamhub.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProjectTest {

    private val validProjectId = ProjectId("project-001")
    private val validTeamId = TeamId("team-001")
    private val validName = ProjectName.from("Intelligent Ecosystem")!!
    private val validDescription = ProjectDescription.fromNullable("Core infrastructure initiative.")

    @Test
    fun instantiatesValidActiveProject() {
        val project = Project(
            id = validProjectId,
            teamId = validTeamId,
            name = validName,
            description = validDescription,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_000L,
            status = ProjectStatus.ACTIVE,
        )

        assertEquals(validProjectId, project.id)
        assertEquals(validTeamId, project.teamId)
        assertEquals(validName, project.name)
        assertEquals(validDescription, project.description)
        assertEquals(1_000L, project.createdAtEpochMillis)
        assertEquals(1_000L, project.updatedAtEpochMillis)
        assertEquals(ProjectStatus.ACTIVE, project.status)
    }

    @Test
    fun rejectsNegativeCreationTimestamp() {
        assertFailsWith<IllegalArgumentException> {
            Project(
                id = validProjectId,
                teamId = validTeamId,
                name = validName,
                description = validDescription,
                createdAtEpochMillis = -1L,
                updatedAtEpochMillis = 0L,
            )
        }
    }

    @Test
    fun rejectsUpdatedTimestampPrecedingCreationTimestamp() {
        assertFailsWith<IllegalArgumentException> {
            Project(
                id = validProjectId,
                teamId = validTeamId,
                name = validName,
                description = validDescription,
                createdAtEpochMillis = 2_000L,
                updatedAtEpochMillis = 1_999L,
            )
        }
    }

    @Test
    fun renamedPreservesIdentityAndUpdatesTimestamp() {
        val project = Project(
            id = validProjectId,
            teamId = validTeamId,
            name = validName,
            description = validDescription,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_000L,
        )

        val newName = ProjectName.from("Telemetry V2")!!
        val newDescription = ProjectDescription.fromNullable("Updated telemetry subsystem")
        val updated = project.renamed(newName, newDescription, 2_500L)

        assertEquals(validProjectId, updated.id)
        assertEquals(validTeamId, updated.teamId)
        assertEquals(newName, updated.name)
        assertEquals(newDescription, updated.description)
        assertEquals(1_000L, updated.createdAtEpochMillis)
        assertEquals(2_500L, updated.updatedAtEpochMillis)
        assertEquals(ProjectStatus.ACTIVE, updated.status)
    }

    @Test
    fun archivedTransitionsStatusAndUpdatesTimestamp() {
        val project = Project(
            id = validProjectId,
            teamId = validTeamId,
            name = validName,
            description = validDescription,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_000L,
            status = ProjectStatus.ACTIVE,
        )

        val archived = project.archived(3_000L)
        assertEquals(ProjectStatus.ARCHIVED, archived.status)
        assertEquals(3_000L, archived.updatedAtEpochMillis)

        // Attempting to archive an already archived project must fail
        assertFailsWith<IllegalStateException> {
            archived.archived(4_000L)
        }
    }

    @Test
    fun restoredTransitionsStatusAndUpdatesTimestamp() {
        val project = Project(
            id = validProjectId,
            teamId = validTeamId,
            name = validName,
            description = validDescription,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_000L,
            status = ProjectStatus.ARCHIVED,
        )

        val restored = project.restored(5_000L)
        assertEquals(ProjectStatus.ACTIVE, restored.status)
        assertEquals(5_000L, restored.updatedAtEpochMillis)

        // Attempting to restore an already active project must fail
        assertFailsWith<IllegalStateException> {
            restored.restored(6_000L)
        }
    }
}
