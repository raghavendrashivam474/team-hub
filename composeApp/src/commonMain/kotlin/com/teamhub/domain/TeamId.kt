package com.teamhub.domain

/**
 * Unique, internally generated identity of a Team.
 *
 * Team identity is never supplied by the user; it is minted by the
 * application when a Team is created and never changes afterwards.
 */
@JvmInline
value class TeamId(val value: String) {

    init {
        require(value.isNotBlank()) { "TeamId must not be blank." }
    }

    override fun toString(): String = value
}