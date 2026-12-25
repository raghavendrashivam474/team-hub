package com.teamhub.adapters.persistence

import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.KnowledgeCategory
import com.teamhub.domain.KnowledgeContent
import com.teamhub.domain.KnowledgeEntry
import com.teamhub.domain.KnowledgeEntryId
import com.teamhub.domain.KnowledgeTitle
import com.teamhub.domain.Team
import com.teamhub.domain.TeamDescription
import com.teamhub.domain.TeamId
import com.teamhub.domain.TeamName
import com.teamhub.ports.KnowledgePersistenceException
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlDelightKnowledgeRepositoryTest {

    private fun withTempDatabaseFile(block: suspend (File) -> Unit) = runTest {
        val tempDir = Files.createTempDirectory("teamhub-knowledge-sqlite-test").toFile()
        val dbFile = File(tempDir, "teamhub-test.db")
        try {
            block(dbFile)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private suspend fun insertTestTeam(database: TeamHubDatabase, teamId: String, name: String): Team {
        val team = Team(
            id = TeamId(teamId),
            name = TeamName.from(name)!!,
            description = TeamDescription.fromNullable("Test team description"),
            createdAtEpochMillis = 1_000L,
        )
        SqlDelightTeamRepository(database).createTeam(team)
        return team
    }

    @Test
    fun emptyDatabaseReturnsEmptyListForTeamAndNullForId() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            assertEquals(0, repo.getEntriesByTeam(team.id).size)
            assertEquals(0, repo.getEntriesByTeam(team.id, KnowledgeCategory.TECHNICAL).size)
            assertNull(repo.getEntryById(team.id, KnowledgeEntryId("unknown-entry")))
        } finally {
            driver.close()
        }
    }

    @Test
    fun insertsAndRetrievesKnowledgeEntryScopedToTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            val entry = KnowledgeEntry(
                id = KnowledgeEntryId("entry-001"),
                teamId = team.id,
                title = KnowledgeTitle.from("Architecture Decision: SQLDelight")!!,
                content = KnowledgeContent.from("We chose SQLDelight for local-first typed SQL persistence.")!!,
                category = KnowledgeCategory.DECISION,
                createdAtEpochMillis = 1_700_000_100_000L,
                updatedAtEpochMillis = 1_700_000_100_000L,
            )

            repo.createEntry(entry)

            val retrieved = repo.getEntryById(team.id, entry.id)
            assertNotNull(retrieved)
            assertEquals(entry, retrieved)

            val list = repo.getEntriesByTeam(team.id)
            assertEquals(1, list.size)
            assertEquals(entry, list[0])
        } finally {
            driver.close()
        }
    }

    @Test
    fun supportsMultipleTeamsWithCompleteDataIsolation() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)
            val teamAlpha = insertTestTeam(database, "team-alpha", "Team Alpha")
            val teamBeta = insertTestTeam(database, "team-beta", "Team Beta")

            val entryA1 = KnowledgeEntry(KnowledgeEntryId("k-a1"), teamAlpha.id, KnowledgeTitle.from("Alpha Doc 1")!!, KnowledgeContent.from("Content A1")!!, KnowledgeCategory.GENERAL, 1_000L, 1_000L)
            val entryA2 = KnowledgeEntry(KnowledgeEntryId("k-a2"), teamAlpha.id, KnowledgeTitle.from("Alpha Doc 2")!!, KnowledgeContent.from("Content A2")!!, KnowledgeCategory.TECHNICAL, 2_000L, 2_000L)
            val entryB1 = KnowledgeEntry(KnowledgeEntryId("k-b1"), teamBeta.id, KnowledgeTitle.from("Beta Doc 1")!!, KnowledgeContent.from("Content B1")!!, KnowledgeCategory.PROCESS, 3_000L, 3_000L)

            repo.createEntry(entryA1)
            repo.createEntry(entryA2)
            repo.createEntry(entryB1)

            // Team Alpha sees only A2 (newest) and A1
            val alphaEntries = repo.getEntriesByTeam(teamAlpha.id)
            assertEquals(2, alphaEntries.size)
            assertEquals(entryA2, alphaEntries[0])
            assertEquals(entryA1, alphaEntries[1])

            // Team Beta sees only B1
            val betaEntries = repo.getEntriesByTeam(teamBeta.id)
            assertEquals(1, betaEntries.size)
            assertEquals(entryB1, betaEntries[0])

            // Cross-team retrieval by ID MUST fail (return null)
            assertNull(repo.getEntryById(teamBeta.id, entryA1.id))
            assertNull(repo.getEntryById(teamBeta.id, entryA2.id))
            assertNull(repo.getEntryById(teamAlpha.id, entryB1.id))
        } finally {
            driver.close()
        }
    }

    @Test
    fun filtersEntriesByCategoryWithinTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            val techEntry = KnowledgeEntry(KnowledgeEntryId("k-tech"), team.id, KnowledgeTitle.from("Tech Spec")!!, KnowledgeContent.from("Kotlin multiplatform setup")!!, KnowledgeCategory.TECHNICAL, 1_000L, 1_000L)
            val decisionEntry = KnowledgeEntry(KnowledgeEntryId("k-dec"), team.id, KnowledgeTitle.from("ADR 01")!!, KnowledgeContent.from("Use SQLite pragma foreign keys")!!, KnowledgeCategory.DECISION, 2_000L, 2_000L)
            val uncategorized = KnowledgeEntry(KnowledgeEntryId("k-none"), team.id, KnowledgeTitle.from("Notes")!!, KnowledgeContent.from("Misc thoughts")!!, null, 3_000L, 3_000L)

            repo.createEntry(techEntry)
            repo.createEntry(decisionEntry)
            repo.createEntry(uncategorized)

            val techList = repo.getEntriesByTeam(team.id, KnowledgeCategory.TECHNICAL)
            assertEquals(1, techList.size)
            assertEquals(techEntry, techList[0])

            val decisionList = repo.getEntriesByTeam(team.id, KnowledgeCategory.DECISION)
            assertEquals(1, decisionList.size)
            assertEquals(decisionEntry, decisionList[0])

            val referenceList = repo.getEntriesByTeam(team.id, KnowledgeCategory.REFERENCE)
            assertEquals(0, referenceList.size)
        } finally {
            driver.close()
        }
    }

    @Test
    fun updatesKnowledgeEntryScopedToTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            val initial = KnowledgeEntry(
                id = KnowledgeEntryId("k-mod"),
                teamId = team.id,
                title = KnowledgeTitle.from("Draft Title")!!,
                content = KnowledgeContent.from("Draft Content")!!,
                category = KnowledgeCategory.GENERAL,
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L,
            )
            repo.createEntry(initial)

            val updated = initial.updated(
                title = KnowledgeTitle.from("Final Title")!!,
                content = KnowledgeContent.from("Final Content")!!,
                category = KnowledgeCategory.TECHNICAL,
                updatedAtEpochMillis = 2_500L,
            )
            repo.updateEntry(updated)

            val fetched = repo.getEntryById(team.id, initial.id)
            assertNotNull(fetched)
            assertEquals("Final Title", fetched.title.value)
            assertEquals("Final Content", fetched.content.value)
            assertEquals(KnowledgeCategory.TECHNICAL, fetched.category)
            assertEquals(1_000L, fetched.createdAtEpochMillis)
            assertEquals(2_500L, fetched.updatedAtEpochMillis)
        } finally {
            driver.close()
        }
    }

    @Test
    fun deletesKnowledgeEntryScopedToTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)
            val teamAlpha = insertTestTeam(database, "team-alpha", "Team Alpha")
            val teamBeta = insertTestTeam(database, "team-beta", "Team Beta")

            val entry = KnowledgeEntry(KnowledgeEntryId("k-del"), teamAlpha.id, KnowledgeTitle.from("To Delete")!!, KnowledgeContent.from("Delete me")!!, null, 1_000L, 1_000L)
            repo.createEntry(entry)

            // Cross-team delete MUST fail safely and delete nothing
            val crossDeleteResult = repo.deleteEntry(teamBeta.id, entry.id)
            assertFalse(crossDeleteResult)
            assertNotNull(repo.getEntryById(teamAlpha.id, entry.id))

            // Authoritative team delete succeeds
            val authorizedDeleteResult = repo.deleteEntry(teamAlpha.id, entry.id)
            assertTrue(authorizedDeleteResult)
            assertNull(repo.getEntryById(teamAlpha.id, entry.id))

            // Repeated delete returns false (not found)
            assertFalse(repo.deleteEntry(teamAlpha.id, entry.id))
        } finally {
            driver.close()
        }
    }

    @Test
    fun searchesByTitleAndContentCaseInsensitiveWithinTeam() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)
            val team = insertTestTeam(database, "team-alpha", "Team Alpha")

            val e1 = KnowledgeEntry(KnowledgeEntryId("k-s1"), team.id, KnowledgeTitle.from("Hexagonal Architecture Guide")!!, KnowledgeContent.from("Ports and adapters isolation pattern")!!, KnowledgeCategory.TECHNICAL, 1_000L, 1_000L)
            val e2 = KnowledgeEntry(KnowledgeEntryId("k-s2"), team.id, KnowledgeTitle.from("Release Checklist")!!, KnowledgeContent.from("Ensure SQLite migrations are tested")!!, KnowledgeCategory.PROCESS, 2_000L, 2_000L)
            val e3 = KnowledgeEntry(KnowledgeEntryId("k-s3"), team.id, KnowledgeTitle.from("Design Tokens")!!, KnowledgeContent.from("Hex colors and typography specs")!!, KnowledgeCategory.REFERENCE, 3_000L, 3_000L)

            repo.createEntry(e1)
            repo.createEntry(e2)
            repo.createEntry(e3)

            // Search by title match ("hexagonal") -> e1
            val titleMatches = repo.searchEntries(team.id, "hexagonal")
            assertEquals(1, titleMatches.size)
            assertEquals(e1, titleMatches[0])

            // Search by content match ("sqlite") -> e2
            val contentMatches = repo.searchEntries(team.id, "SQLITE")
            assertEquals(1, contentMatches.size)
            assertEquals(e2, contentMatches[0])

            // Search matching multiple ("hex" in title of e1 and content of e3) -> e3 (newest), e1
            val multiMatches = repo.searchEntries(team.id, "Hex")
            assertEquals(2, multiMatches.size)
            assertEquals(e3, multiMatches[0])
            assertEquals(e1, multiMatches[1])

            // Search with category constraint
            val categoryScopedSearch = repo.searchEntries(team.id, "Hex", KnowledgeCategory.TECHNICAL)
            assertEquals(1, categoryScopedSearch.size)
            assertEquals(e1, categoryScopedSearch[0])
        } finally {
            driver.close()
        }
    }

    @Test
    fun enforcesForeignKeyConstraintOnTeamId() = withTempDatabaseFile { dbFile ->
        val driver = DesktopDatabaseDriverFactory(dbFile).createDriver()
        try {
            val database = TeamHubDatabase(driver)
            val repo = SqlDelightKnowledgeRepository(database)

            val orphanEntry = KnowledgeEntry(
                id = KnowledgeEntryId("k-orphan"),
                teamId = TeamId("non-existent-team"),
                title = KnowledgeTitle.from("Orphan Entry")!!,
                content = KnowledgeContent.from("Should fail foreign key check")!!,
                category = null,
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L,
            )

            assertFailsWith<KnowledgePersistenceException> {
                repo.createEntry(orphanEntry)
            }
        } finally {
            driver.close()
        }
    }
}
