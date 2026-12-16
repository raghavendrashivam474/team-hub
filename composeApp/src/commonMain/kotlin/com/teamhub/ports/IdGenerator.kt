package com.teamhub.ports

import com.teamhub.domain.TeamId

/**
 * Port for minting unique Team identities.
 * Kept behind an interface so tests are deterministic and the
 * generation strategy remains replaceable.
 */
interface IdGenerator {
    fun newTeamId(): TeamId
}