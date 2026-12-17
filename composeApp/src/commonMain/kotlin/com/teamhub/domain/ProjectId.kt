package com.teamhub.domain

import kotlin.jvm.JvmInline

/**
 * Unique, internally generated identity of a Project.
 *
 * Project identity is minted by the application when a Project is created
 * and never changes afterwards. It is completely independent of the project name
 * and owning team identity.
 */
@JvmInline
value class ProjectId(val value: String) {

    init {
        require(value.isNotBlank()) { "ProjectId must not be blank." }
    }

    override fun toString(): String = value
}
