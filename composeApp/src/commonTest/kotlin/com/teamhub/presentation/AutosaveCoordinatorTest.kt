package com.teamhub.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class AutosaveCoordinatorTest {

    @Test
    fun debouncesChangesAndSavesAfterInactivity() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)

        var saveCount = 0
        var savedContent = ""

        val coordinator = AutosaveCoordinator<String>(
            scope = testScope,
            debounceDelayMillis = 800L,
            periodicIntervalMillis = 30_000L,
            onPersist = { content ->
                saveCount++
                savedContent = content
                Result.success(1_000L)
            },
        )

        coordinator.onContentChanged("A")
        testScope.advanceTimeBy(300L)
        assertIs<SaveStatus.UnsavedChanges>(coordinator.status.value)
        assertEquals(0, saveCount)

        coordinator.onContentChanged("Apollo")
        testScope.advanceTimeBy(850L)

        assertEquals(1, saveCount)
        assertEquals("Apollo", savedContent)
        assertIs<SaveStatus.Saved>(coordinator.status.value)

        coordinator.stop()
    }

    @Test
    fun flushImmediatelyPersistsUnsavedContent() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)

        var savedContent = ""
        val coordinator = AutosaveCoordinator<String>(
            scope = testScope,
            debounceDelayMillis = 1_000L,
            periodicIntervalMillis = 30_000L,
            onPersist = { content ->
                savedContent = content
                Result.success(2_000L)
            },
        )

        coordinator.onContentChanged("Immediate Flush")
        coordinator.flush()
        testScope.advanceTimeBy(10L)

        assertEquals("Immediate Flush", savedContent)
        assertIs<SaveStatus.Saved>(coordinator.status.value)

        coordinator.stop()
    }

    @Test
    fun surfacesSaveErrorsAccurately() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)

        val coordinator = AutosaveCoordinator<String>(
            scope = testScope,
            debounceDelayMillis = 100L,
            periodicIntervalMillis = 30_000L,
            onPersist = {
                Result.failure(RuntimeException("Storage full"))
            },
        )

        coordinator.onContentChanged("Failing Draft")
        testScope.advanceTimeBy(150L)

        val errorStatus = assertIs<SaveStatus.Error>(coordinator.status.value)
        assertEquals("Storage full", errorStatus.message)

        coordinator.stop()
    }

    @Test
    fun periodicSafeguardPersistsDirtyContent() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)

        var savedContent = ""
        val coordinator = AutosaveCoordinator<String>(
            scope = testScope,
            debounceDelayMillis = 60_000L, // long debounce
            periodicIntervalMillis = 10_000L, // fast periodic
            onPersist = { content ->
                savedContent = content
                Result.success(3_000L)
            },
        )

        coordinator.onContentChanged("Periodic Save Content")
        // Advance past periodic interval (10s) before debounce (60s)
        testScope.advanceTimeBy(10_500L)

        assertEquals("Periodic Save Content", savedContent)
        assertIs<SaveStatus.Saved>(coordinator.status.value)

        coordinator.stop()
    }
}