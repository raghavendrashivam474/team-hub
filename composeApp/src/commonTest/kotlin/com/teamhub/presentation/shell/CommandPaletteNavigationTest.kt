package com.teamhub.presentation.shell

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Unit tests for Command Palette navigation search, destination resolution,
 * and command execution per TH-03.5 Section 11.
 */
class CommandPaletteNavigationTest {

    @Test
    fun testCommandExecutionTriggersAction() {
        var executed = false
        val command = StandardNavCommand(
            id = "test_cmd",
            title = "Test Command",
            subtitle = "Test Subtitle",
            category = CommandCategory.ACTIONS,
            action = { executed = true },
        )

        command.execute()

        assertTrue(executed, "Command execution must invoke registered action callback.")
    }

    @Test
    fun testCommandFilteringMatchesTitleCaseInsensitively() {
        val commands = listOf(
            StandardNavCommand("1", "Workspace Home", "Overview", CommandCategory.WORKSPACE) {},
            StandardNavCommand("2", "Projects Directory", "All projects", CommandCategory.WORKSPACE) {},
            StandardNavCommand("3", "Alpha Project", "Active project", CommandCategory.PROJECTS) {},
        )

        val query = "alpha"
        val results = filterCommands(commands, query)

        assertEquals(1, results.size)
        assertEquals("Alpha Project", results.first().title)
    }

    @Test
    fun testCommandFilteringMatchesSubtitle() {
        val commands = listOf(
            StandardNavCommand("1", "Workspace Home", "Active team summary", CommandCategory.WORKSPACE) {},
            StandardNavCommand("2", "Projects Directory", "Team projects catalog", CommandCategory.WORKSPACE) {},
        )

        val query = "summary"
        val results = filterCommands(commands, query)

        assertEquals(1, results.size)
        assertEquals("Workspace Home", results.first().title)
    }

    @Test
    fun testCommandFilteringMatchesCategory() {
        val commands = listOf(
            StandardNavCommand("1", "Workspace Home", null, CommandCategory.WORKSPACE) {},
            StandardNavCommand("2", "Alpha Project", null, CommandCategory.PROJECTS) {},
            StandardNavCommand("3", "Create Project", null, CommandCategory.ACTIONS) {},
        )

        val query = "actions"
        val results = filterCommands(commands, query)

        assertEquals(1, results.size)
        assertEquals(CommandCategory.ACTIONS, results.first().category)
    }

    @Test
    fun testCommandFilteringBlankQueryReturnsAllCommands() {
        val commands = listOf(
            StandardNavCommand("1", "Home", null, CommandCategory.WORKSPACE) {},
            StandardNavCommand("2", "Projects", null, CommandCategory.PROJECTS) {},
        )

        assertEquals(2, filterCommands(commands, "").size)
        assertEquals(2, filterCommands(commands, "   ").size)
    }

    @Test
    fun testCommandFilteringNoMatchReturnsEmptyList() {
        val commands = listOf(
            StandardNavCommand("1", "Home", "Overview", CommandCategory.WORKSPACE) {},
            StandardNavCommand("2", "Projects", "Catalog", CommandCategory.PROJECTS) {},
        )

        val results = filterCommands(commands, "nonexistent_destination_query")

        assertTrue(results.isEmpty(), "Non-matching query must return empty list.")
    }

    @Test
    fun testCommandCategoriesCoverExpectedTaxonomy() {
        val categories = CommandCategory.entries

        assertTrue(categories.contains(CommandCategory.WORKSPACE))
        assertTrue(categories.contains(CommandCategory.PROJECTS))
        assertTrue(categories.contains(CommandCategory.TEAMS))
        assertTrue(categories.contains(CommandCategory.ACTIONS))
    }

    private fun filterCommands(commands: List<NavigationCommand>, query: String): List<NavigationCommand> {
        if (query.isBlank()) return commands
        return commands.filter {
            it.title.contains(query, ignoreCase = true) ||
                    (it.subtitle?.contains(query, ignoreCase = true) == true) ||
                    it.category.title.contains(query, ignoreCase = true)
        }
    }
}