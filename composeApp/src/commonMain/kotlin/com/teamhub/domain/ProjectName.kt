package com.teamhub.domain

import kotlin.jvm.JvmInline

/**
 * Validated, normalized name of a Project.
 *
 * Invariants:
 * - Never blank.
 * - Leading and trailing whitespace is trimmed.
 * - Length between 1 and 50 characters inclusive.
 */
@JvmInline
value class ProjectName private constructor(val value: String) {

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 50

        /**
         * Normalizes raw input and returns a valid ProjectName,
         * or null when the input is blank or exceeds 50 characters.
         */
        fun from(raw: String): ProjectName? {
            val normalized = raw.trim()
            return if (normalized.isEmpty() || normalized.length > MAX_LENGTH) {
                null
            } else {
                ProjectName(normalized)
            }
        }
    }
}
