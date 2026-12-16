package com.teamhub.testing

import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.ports.IdGenerator
import com.teamhub.ports.TeamPersistenceException
import com.teamhub.ports.TeamRepository
import com.teamhub.ports.TimeProvider

class FakeTeamRepository : TeamRepository {
    val storedTeams = mutableListOf<Team>()
    var failureOnWrite: TeamPersistenceException? = null
    var failureOnRead: TeamPersistenceException? = null

    override suspend fun createTeam(team: Team) {
        failureOnWrite?.let { throw it }
        storedTeams.add(team)
    }

    override suspend fun getTeam(): Team? {
        failureOnRead?.let { throw it }
        return storedTeams.lastOrNull()
    }
}

class FakeIdGenerator(private val nextId: String = "team-001") : IdGenerator {
    override fun newTeamId(): TeamId = TeamId(nextId)
}

class FakeTimeProvider(private val fixedMillis: Long = 1_700_000_000_000L) : TimeProvider {
    override fun nowEpochMillis(): Long = fixedMillis
}