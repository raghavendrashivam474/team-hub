package com.teamhub.domain

/**
 * Field-level difference between a committed record and an unfinished draft.
 */
data class FieldDifference(
    val fieldName: String,
    val committedValue: String?,
    val draftValue: String?,
    val hasDifference: Boolean = (committedValue?.trim() ?: "") != (draftValue?.trim() ?: ""),
)

/**
 * Aggregate comparison result between a recovered draft and its committed counterpart.
 */
data class DraftComparison(
    val draftId: DraftId,
    val draftType: DraftType,
    val associatedRecordId: String?,
    val differences: List<FieldDifference>,
) {
    val hasDifferences: Boolean
        get() = differences.any { it.hasDifference }
}