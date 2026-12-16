package com.teamhub.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Save indicator statuses for transparent user feedback.
 */
sealed interface SaveStatus {
    data object Idle : SaveStatus
    data object UnsavedChanges : SaveStatus
    data object Saving : SaveStatus
    data class Saved(val savedAtEpochMillis: Long) : SaveStatus
    data class Error(val message: String) : SaveStatus
}

/**
 * Reusable hybrid autosave engine implementing Brief §5 (TH-02.3):
 * 1. Debounced inactivity trigger (default: 800ms)
 * 2. Periodic safeguard timer (default: 30s)
 * 3. Immediate flush for lifecycle / navigation events
 */
class AutosaveCoordinator<T>(
    private val scope: CoroutineScope,
    private val debounceDelayMillis: Long = 800L,
    private val periodicIntervalMillis: Long = 30_000L,
    private val onPersist: suspend (T) -> Result<Long>,
) {
    private val _status = MutableStateFlow<SaveStatus>(SaveStatus.Idle)
    val status: StateFlow<SaveStatus> = _status.asStateFlow()

    private var latestValue: T? = null
    private var lastSavedValue: T? = null

    private var debounceJob: Job? = null
    private var periodicJob: Job? = null

    init {
        startPeriodicSafeguard()
    }

    fun onContentChanged(newValue: T) {
        latestValue = newValue
        if (newValue != lastSavedValue) {
            _status.value = SaveStatus.UnsavedChanges
            debounceJob?.cancel()
            debounceJob = scope.launch {
                delay(debounceDelayMillis)
                performSave()
            }
        }
    }

    suspend fun flush(): Boolean = performSave()

    fun reset(initialValue: T? = null) {
        debounceJob?.cancel()
        latestValue = initialValue
        lastSavedValue = initialValue
        _status.value = SaveStatus.Idle
    }

    fun stop() {
        debounceJob?.cancel()
        periodicJob?.cancel()
    }

    private fun startPeriodicSafeguard() {
        if (periodicIntervalMillis <= 0L) return
        periodicJob?.cancel()
        periodicJob = scope.launch {
            while (isActive) {
                delay(periodicIntervalMillis)
                if (latestValue != null && latestValue != lastSavedValue) {
                    performSave()
                }
            }
        }
    }

    private suspend fun performSave(): Boolean {
        val toSave = latestValue ?: return true
        if (toSave == lastSavedValue) return true

        _status.value = SaveStatus.Saving
        val result = onPersist(toSave)
        return if (result.isSuccess) {
            lastSavedValue = toSave
            _status.value = SaveStatus.Saved(result.getOrDefault(System.currentTimeMillis()))
            true
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Autosave failed."
            _status.value = SaveStatus.Error(errorMsg)
            false
        }
    }
}
