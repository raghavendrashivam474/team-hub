package com.teamhub.application

import com.teamhub.domain.Draft
import com.teamhub.domain.DraftId
import com.teamhub.domain.DraftMetadata
import com.teamhub.domain.DraftType
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.testing.FakeTeamRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CompareDraftUseCaseTest {

    private val teamRepo = FakeTeamRepository()
    private val useCase = CompareDraftUseCase(teamRepo)

    private val committedTeam = Team(
        id = TeamId("team-001"),
        name = TeamName.from("Aryntra")!!,
        description = TeamDescription.fromNullable("Original description"),
        createdAtEpochMillis = 1_000L,
    )

    private val sampleDraft = Draft(
        id = DraftId("draft-001"),
        type = DraftType.TEAM_CREATION,
        payloadJson = """{"name":"Aryntra Prime","description":"Updated description"}""",
        metadata = DraftMetadata(createdAtEpochMillis = 1_000L, updatedAtEpochMillis = 1_200L),
    )

    @Test
    fun detectsDifferencesAgainstCommittedTeam() = runTest {
        teamRepo.createTeam(committedTeam)
        val result = useCase.compareTeamCreationDraft(
            draft = sampleDraft,
            draftName = "Aryntra Prime",
            draftDescription = "Updated description",
        )

        val comp = assertIs<CompareDraftResult.Comparison>(result)
        assertTrue(comp.comparison.hasDifferences)
        assertEquals(2, comp.comparison.differences.size)
        assertEquals("Aryntra", comp.comparison.differences[0].committedValue)
        assertEquals("Aryntra Prime", comp.comparison.differences[0].draftValue)
    }

    @Test
    fun reportsNoDifferencesWhenValuesMatch() = runTest {
        teamRepo.createTeam(committedTeam)
        val result = useCase.compareTeamCreationDraft(
            draft = sampleDraft,
            draftName = "Aryntra",
            draftDescription = "Original description",
        )

        val comp = assertIs<CompareDraftResult.Comparison>(result)
        assertFalse(comp.comparison.hasDifferences)
    }
}