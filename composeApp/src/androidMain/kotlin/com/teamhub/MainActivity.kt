package com.teamhub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.teamhub.adapters.persistence.AndroidDatabaseDriverFactory
import com.teamhub.adapters.persistence.SqlDelightTeamRepository
import com.teamhub.adapters.system.SystemTimeProvider
import com.teamhub.adapters.system.UuidTeamIdGenerator
import com.teamhub.application.CreateTeamUseCase
import com.teamhub.application.GetCurrentTeamUseCase
import com.teamhub.db.TeamHubDatabase
import com.teamhub.presentation.TeamHubViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TeamHubViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val driver = AndroidDatabaseDriverFactory(applicationContext).createDriver()
        val database = TeamHubDatabase(driver)
        val repository = SqlDelightTeamRepository(database)
        val createUseCase = CreateTeamUseCase(
            teamRepository = repository,
            idGenerator = UuidTeamIdGenerator(),
            timeProvider = SystemTimeProvider(),
        )
        val getUseCase = GetCurrentTeamUseCase(repository)

        viewModel = TeamHubViewModel(
            createTeamUseCase = createUseCase,
            getCurrentTeamUseCase = getUseCase,
            scope = lifecycleScope,
        )

        setContent {
            App(viewModel)
        }
    }
}