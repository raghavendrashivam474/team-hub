package com.teamhub.adapters.system

import com.teamhub.domain.TeamId
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.TimeProvider
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Generates unique Team IDs using Kotlin's multiplatform UUID facility.
 */
class UuidTeamIdGenerator : IdGenerator {
    @OptIn(ExperimentalUuidApi::class)
    override fun newTeamId(): TeamId = TeamId("team-${Uuid.random()}")
}

/**
 * Supplies wall-clock epoch milliseconds from the host platform.
 */
class SystemTimeProvider : TimeProvider {
    override fun nowEpochMillis(): Long = System.currentTimeMillis()
}