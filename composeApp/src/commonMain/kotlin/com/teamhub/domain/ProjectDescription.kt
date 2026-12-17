package com.teamhub.domain

import kotlin.jvm.JvmInline

/**
 * Optional, normalized description of a Project.
 *
 * Invariants:
 * - Missing, empty, or whitespace-only descriptions are normalized to null.
 * - Non-empty descriptions are trimmed.
 * - Maximum length of 500 characters.
 */
@JvmInline
value class ProjectDescription private constructor(val value: String) {

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 500

        /**
         * Normalizes raw input and returns a valid ProjectDescription,
         * or null when the input is blank or exceeds 500 characters.
         */
        fun fromNullable(raw: String?): ProjectDescription? {
            if (raw == null) return null
            val normalized = raw.trim()
            return if (normalized.isEmpty() || normalized.length > MAX_LENGTH) {
                null
            } else {
                ProjectDescription(normalized)
            }
        }
    }
}
