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
import com.teamhub.adapters.persistence.SqlDelightTeamRepository
import com.teamhub.adapters.system.SystemTimeProvider
import com.teamhub.adapters.system.UuidTeamIdGenerator
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.db.TeamHubDatabase
import com.teamhub.presentation.TeamHubViewModel

fun main() = application {
    val windowState = rememberWindowState(
        size = DpSize(1080.dp, 720.dp),
        position = WindowPosition.Aligned(Alignment.Center)
    )

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Team Hub"
    ) {
        val coroutineScope = rememberCoroutineScope()
        val viewModel = remember {
            val driver = DesktopDatabaseDriverFactory().createDriver()
            val database = TeamHubDatabase(driver)
            val repository = SqlDelightTeamRepository(database)
            val createUseCase = CreateTeamUseCase(
                teamRepository = repository,
                idGenerator = UuidTeamIdGenerator(),
                timeProvider = SystemTimeProvider(),
            )
            val getUseCase = GetCurrentTeamUseCase(repository)

            TeamHubViewModel(
                createTeamUseCase = createUseCase,
                getCurrentTeamUseCase = getUseCase,
                scope = coroutineScope,
            )
        }

        App(viewModel)
    }
}