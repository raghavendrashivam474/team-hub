package com.teamhub.domain

/**
 * The Team aggregate root — the persistent organizational unit of Team Hub.
 *
 * Projects are temporary; a Team's identity and collective knowledge
 * should endure. This entity carries only the identity established
 * during TH-01 (First Manifestation).
 */
data class Team(
    val id: TeamId,
    val name: TeamName,
    val description: TeamDescription?,
    val createdAtEpochMillis: Long,
) {
    init {
        require(createdAtEpochMillis >= 0) {
            "Team creation timestamp must not be negative."
        }
    }
}