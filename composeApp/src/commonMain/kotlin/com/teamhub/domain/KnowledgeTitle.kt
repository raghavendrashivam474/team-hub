package com.teamhub.domain

import kotlin.jvm.JvmInline

/**
 * Value object for a KnowledgeEntry's title.
 * Invariants: Required, trimmed, non-blank, max 120 characters.
 */
@JvmInline
value class KnowledgeTitle private constructor(val value: String) {

    companion object {
        const val MAX_LENGTH = 120

        fun from(raw: String): KnowledgeTitle? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) {
                return null
            }
            return KnowledgeTitle(trimmed)
        }
    }

    override fun toString(): String = value
}
