package com.teamhub.domain

import kotlin.jvm.JvmInline

/**
 * Value object representing the durable identity of a [KnowledgeEntry].
 */
@JvmInline
value class KnowledgeEntryId(val value: String) {
    init {
        require(value.isNotBlank()) { "KnowledgeEntryId must not be blank." }
    }

    override fun toString(): String = value
}
