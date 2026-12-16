package com.teamhub.domain

/**
 * Optional, normalized description of a Team.
 *
 * A missing, empty, or whitespace-only description is normalized to null.
 */
@JvmInline
value class TeamDescription private constructor(val value: String) {

    override fun toString(): String = value

    companion object {

        fun fromNullable(raw: String?): TeamDescription? {
            if (raw == null) return null
            val normalized = raw.trim()
            return if (normalized.isEmpty()) null else TeamDescription(normalized)
        }
    }
}