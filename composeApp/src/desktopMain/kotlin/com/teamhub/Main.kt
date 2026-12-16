package com.teamhub

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.teamhub.adapters.persistence.DesktopDatabaseDriverFactory
import com.teamhub.adapters.persistence.SqlDelightDraftRepository
import com.teamhub.adapters.persistence.SqlDelightSessionRepository
import com.teamhub.adapters.persistence.SqlDelightTeamRepository
import com.teamhub.adapters.system.SystemTimeProvider
import com.teamhub.adapters.system.UuidIdGenerator
import com.teamhub.application.CompareDraftUseCase
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.DiscardDraftUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.application.GetDraftUseCase
import com.teamhub.application.GetTeamByIdUseCase
import com.teamhub.application.ListTeamsUseCase
import com.teamhub.application.PurgeStaleDraftsUseCase
import com.teamhub.application.RestoreSessionUseCase
import com.teamhub.application.SaveDraftUseCase
import com.teamhub.application.SaveSessionUseCase
import com.teamhub.application.SwitchActiveTeamUseCase
import com.teamhub.application.UpdateTeamUseCase
import com.teamhub.db.TeamHubDatabase
import com.teamhub.presentation.TeamHubViewModel

fun main() = application {
    val windowState = rememberWindowState(
        size = DpSize(1080.dp, 720.dp),
        position = WindowPosition.Aligned(Alignment.Center),
    )
    val coroutineScope = rememberCoroutineScope()

    val viewModel = remember {
        val driver = DesktopDatabaseDriverFactory().createDriver()
        val database = TeamHubDatabase(driver)
        val teamRepository = SqlDelightTeamRepository(database)
        val sessionRepository = SqlDelightSessionRepository(database)
        val draftRepository = SqlDelightDraftRepository(database)
        val idGenerator = UuidIdGenerator()
        val timeProvider = SystemTimeProvider()

        val createTeamUseCase = CreateTeamUseCase(teamRepository, idGenerator, timeProvider)
        val getCurrentTeamUseCase = GetCurrentTeamUseCase(teamRepository)
        val listTeamsUseCase = ListTeamsUseCase(teamRepository)
        val getTeamByIdUseCase = GetTeamByIdUseCase(teamRepository)
        val updateTeamUseCase = UpdateTeamUseCase(teamRepository)
        val switchActiveTeamUseCase = SwitchActiveTeamUseCase(teamRepository, sessionRepository, timeProvider)
        val saveSessionUseCase = SaveSessionUseCase(sessionRepository, timeProvider)
        val restoreSessionUseCase = RestoreSessionUseCase(sessionRepository, teamRepository)
        val saveDraftUseCase = SaveDraftUseCase(draftRepository, idGenerator, timeProvider)
        val getDraftUseCase = GetDraftUseCase(draftRepository)
        val discardDraftUseCase = DiscardDraftUseCase(draftRepository)
        val compareDraftUseCase = CompareDraftUseCase(teamRepository)
        val purgeStaleDraftsUseCase = PurgeStaleDraftsUseCase(draftRepository, timeProvider)

        TeamHubViewModel(
            createTeamUseCase = createTeamUseCase,
            getCurrentTeamUseCase = getCurrentTeamUseCase,
            listTeamsUseCase = listTeamsUseCase,
            getTeamByIdUseCase = getTeamByIdUseCase,
            updateTeamUseCase = updateTeamUseCase,
            switchActiveTeamUseCase = switchActiveTeamUseCase,
            saveSessionUseCase = saveSessionUseCase,
            restoreSessionUseCase = restoreSessionUseCase,
            saveDraftUseCase = saveDraftUseCase,
            getDraftUseCase = getDraftUseCase,
            discardDraftUseCase = discardDraftUseCase,
            compareDraftUseCase = compareDraftUseCase,
            purgeStaleDraftsUseCase = purgeStaleDraftsUseCase,
            scope = coroutineScope,
        )
    }

    Window(
        onCloseRequest = {
            viewModel.flushAutosave()
            exitApplication()
        },
        state = windowState,
        title = "Team Hub",
    ) {
        App(viewModel)
    }
}
