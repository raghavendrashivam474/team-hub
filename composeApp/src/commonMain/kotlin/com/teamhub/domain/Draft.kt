package com.teamhub.domain

/**
 * Reusable Draft aggregate entity.
 *
 * Preserves unfinished user input independently from committed domain records.
 * Invariants:
 * - [id] cannot be blank.
 * - [payloadJson] represents the serialized draft content.
 * - [metadata] enforces valid lifecycle timestamps and status.
 */
data class Draft(
    val id: DraftId,
    val type: DraftType,
    val associatedRecordId: String? = null,
    val payloadJson: String,
    val metadata: DraftMetadata,
) {
    init {
        require(payloadJson.isNotBlank()) {
            "Draft payload must not be blank."
        }
    }

    /**
     * Produces an updated draft reflecting new user input.
     */
    fun updateContent(
        newPayloadJson: String,
        updatedAtEpochMillis: Long,
    ): Draft = copy(
        payloadJson = newPayloadJson,
        metadata = metadata.copy(
            updatedAtEpochMillis = maxOf(updatedAtEpochMillis, metadata.createdAtEpochMillis),
            status = DraftStatus.ACTIVE,
        ),
    )

    /**
     * Marks the draft as durably saved.
     */
    fun markSaved(savedAtEpochMillis: Long): Draft = copy(
        metadata = metadata.copy(
            updatedAtEpochMillis = maxOf(savedAtEpochMillis, metadata.createdAtEpochMillis),
            status = DraftStatus.SAVED,
        ),
    )

    /**
     * Marks the draft as recoverable on cold start.
     */
    fun markRecoverable(): Draft = copy(
        metadata = metadata.copy(status = DraftStatus.RECOVERABLE),
    )

    /**
     * Marks the draft as discarded.
     */
    fun markDiscarded(discardedAtEpochMillis: Long): Draft = copy(
        metadata = metadata.copy(
            updatedAtEpochMillis = maxOf(discardedAtEpochMillis, metadata.createdAtEpochMillis),
            status = DraftStatus.DISCARDED,
        ),
    )
}