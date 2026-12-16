package com.teamhub.domain

/**
 * Validated, normalized name of a Team.
 *
 * Invariants guaranteed by this type:
 * - Never blank.
 * - Never carries leading or trailing whitespace.
 */
@JvmInline
value class TeamName private constructor(val value: String) {

    override fun toString(): String = value

    companion object {

        /**
         * Normalizes raw input and returns a valid TeamName,
         * or null when the input contains no meaningful characters.
         */
        fun from(raw: String): TeamName? {
            val normalized = raw.trim()
            return if (normalized.isEmpty()) null else TeamName(normalized)
        }
    }
}