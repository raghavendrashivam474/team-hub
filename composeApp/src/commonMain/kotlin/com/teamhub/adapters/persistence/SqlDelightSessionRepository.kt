package com.teamhub.adapters.persistence

import com.teamhub.db.Session_record
import com.teamhub.db.TeamHubDatabase
import com.teamhub.domain.NavigationDestination
import com.teamhub.domain.SessionState
import com.teamhub.domain.TeamId
import com.teamhub.ports.SessionPersistenceException
import com.teamhub.ports.SessionRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqlDelightSessionRepository(
    private val database: TeamHubDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SessionRepository {

    override suspend fun saveSession(session: SessionState): Unit = withContext(ioDispatcher) {
        try {
            database.teamHubDatabaseQueries.insertOrUpdateSession(
                id = CURRENT_SESSION_ID,
                active_team_id = session.activeTeamId?.value,
                last_destination = session.lastDestination.name,
                screen_context_json = session.screenContextJson,
                updated_at_epoch_millis = session.updatedAtEpochMillis,
            )
        } catch (cause: Throwable) {
            throw SessionPersistenceException(
                message = "Failed to persist session state to SQLite storage.",
                cause = cause,
            )
        }
    }

    override suspend fun getSession(): SessionState? = withContext(ioDispatcher) {
        try {
            val record = database.teamHubDatabaseQueries
                .selectCurrentSession()
                .executeAsOneOrNull()
            record?.toDomain()
        } catch (cause: SessionPersistenceException) {
            throw cause
        } catch (cause: Throwable) {
            throw SessionPersistenceException(
                message = "Failed to read session state from SQLite storage.",
                cause = cause,
            )
        }
    }

    override suspend fun clearSession(): Unit = withContext(ioDispatcher) {
        try {
            database.teamHubDatabaseQueries.clearSession()
        } catch (cause: Throwable) {
            throw SessionPersistenceException(
                message = "Failed to clear session state from SQLite storage.",
                cause = cause,
            )
        }
    }

    private fun Session_record.toDomain(): SessionState {
        val destination = NavigationDestination.fromString(last_destination)
            ?: NavigationDestination.WELCOME
        return SessionState(
            activeTeamId = active_team_id?.takeIf { it.isNotBlank() }?.let { TeamId(it) },
            lastDestination = destination,
            screenContextJson = screen_context_json,
            updatedAtEpochMillis = updated_at_epoch_millis,
        )
    }

    companion object {
        private const val CURRENT_SESSION_ID = "current_session"
    }
}