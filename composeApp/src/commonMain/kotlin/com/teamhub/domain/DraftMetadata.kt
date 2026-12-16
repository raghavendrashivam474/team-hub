package com.teamhub.domain

/**
 * Lifecycle and audit metadata for a draft.
 *
 * Invariants:
 * - [createdAtEpochMillis] must not be negative.
 * - [updatedAtEpochMillis] must be >= [createdAtEpochMillis].
 */
data class DraftMetadata(
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val status: DraftStatus = DraftStatus.ACTIVE,
) {
    init {
        require(createdAtEpochMillis >= 0) {
            "Draft creation timestamp must not be negative."
        }
        require(updatedAtEpochMillis >= createdAtEpochMillis) {
            "Draft update timestamp ($updatedAtEpochMillis) cannot precede creation timestamp ($createdAtEpochMillis)."
        }
    }

    /**
     * Determines whether the draft is considered stale based on inactivity age.
     */
    fun isStale(nowEpochMillis: Long, maxAgeMillis: Long = DEFAULT_STALE_AGE_MILLIS): Boolean {
        if (nowEpochMillis < updatedAtEpochMillis) return false
        return (nowEpochMillis - updatedAtEpochMillis) >= maxAgeMillis
    }

    companion object {
        /** Default stale age: 7 days */
        const val DEFAULT_STALE_AGE_MILLIS = 7L * 24L * 60L * 60L * 1000L
    }
}