package com.teamhub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.teamhub.adapters.persistence.AndroidDatabaseDriverFactory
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

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: TeamHubViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val driver = AndroidDatabaseDriverFactory(applicationContext).createDriver()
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

        viewModel = TeamHubViewModel(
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
            scope = lifecycleScope,
        )

        setContent {
            App(viewModel)
        }
    }

    override fun onPause() {
        super.onPause()
        if (::viewModel.isInitialized) {
            viewModel.flushAutosave()
        }
    }
}
