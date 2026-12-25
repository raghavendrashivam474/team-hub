package com.teamhub.domain

import kotlin.jvm.JvmInline

/**
 * Value object for a KnowledgeEntry's content body.
 * Invariants: Required, trimmed, non-blank, max 20,000 characters.
 */
@JvmInline
value class KnowledgeContent private constructor(val value: String) {

    companion object {
        const val MAX_LENGTH = 20_000

        fun from(raw: String): KnowledgeContent? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) {
                return null
            }
            return KnowledgeContent(trimmed)
        }
    }

    override fun toString(): String = value
}
