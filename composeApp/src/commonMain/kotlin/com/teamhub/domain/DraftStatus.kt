package com.teamhub.domain

/**
 * Lifecycle status of a durable draft.
 *
 * Transitions:
 * - ACTIVE: Currently being edited or modified in-memory.
 * - SAVED: Durably written to SQLite and in sync with editor.
 * - RECOVERABLE: Discovered on application cold start after interruption.
 * - DISCARDED: Soft-deleted or marked for user-approved purge.
 */
enum class DraftStatus {
    ACTIVE,
    SAVED,
    RECOVERABLE,
    DISCARDED;

    companion object {
        fun fromString(raw: String?): DraftStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}