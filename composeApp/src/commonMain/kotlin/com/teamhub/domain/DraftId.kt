package com.teamhub.domain

/**
 * Unique, durable identity of an unfinished draft.
 *
 * Invariants:
 * - Value cannot be blank or contain only whitespace.
 */
@JvmInline
value class DraftId(val value: String) {
    init {
        require(value.isNotBlank()) { "DraftId must not be blank." }
    }

    override fun toString(): String = value
}