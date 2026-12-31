package com.example.habit_tracker.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.habit_tracker.data.backup.HabitBackupManager
import com.example.habit_tracker.di.AppContainer
import com.example.habit_tracker.ui.screens.detail.HabitDetailScreen
import com.example.habit_tracker.ui.screens.detail.HabitDetailViewModel
import com.example.habit_tracker.ui.screens.home.HomeDashboardScreen
import com.example.habit_tracker.ui.screens.home.HomeDashboardViewModel
import com.example.habit_tracker.ui.screens.quests.QuestsViewModel
import com.example.habit_tracker.ui.screens.settings.SettingsScreen
import com.example.habit_tracker.ui.screens.settings.SettingsViewModel
import com.example.habit_tracker.ui.screens.stats.StatsScreen
import com.example.habit_tracker.ui.screens.stats.StatsViewModel

@Composable
fun HabitTrackerApp(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable("home") {
                val homeViewModel: HomeDashboardViewModel = viewModel(
                    factory = HomeDashboardViewModel.factory(
                        habitRepository = appContainer.habitRepository,
                        userPreferencesRepository = appContainer.userPreferencesRepository,
                        reminderScheduler = appContainer.reminderScheduler,
                        gamificationRepository = appContainer.gamificationRepository
                    )
                )
                val questsViewModel: QuestsViewModel = viewModel(
                    factory = QuestsViewModel.factory(
                        habitRepository = appContainer.habitRepository,
                        gamificationRepository = appContainer.gamificationRepository,
                        userPreferencesRepository = appContainer.userPreferencesRepository
                    )
                )
                HomeDashboardScreen(
                    viewModel = homeViewModel,
                    questsViewModel = questsViewModel,
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToAnalytics = { navController.navigate("analytics") },
                    onNavigateToDetail = { id -> navController.navigate("habit_detail/$id") }
                )
            }
            composable("analytics") {
                val statsViewModel: StatsViewModel = viewModel(
                    factory = StatsViewModel.factory(
                        habitRepository = appContainer.habitRepository,
                        userPreferencesRepository = appContainer.userPreferencesRepository
                    )
                )
                StatsScreen(
                    viewModel = statsViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("settings") {
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(
                        userPreferencesRepository = appContainer.userPreferencesRepository,
                        backupManager = HabitBackupManager(
                            appContainer.habitRepository,
                            appContainer.reminderScheduler
                        ),
                        habitRepository = appContainer.habitRepository,
                        reminderScheduler = appContainer.reminderScheduler,
                        gamificationRepository = appContainer.gamificationRepository
                    )
                )
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "habit_detail/{habitId}",
                arguments = listOf(navArgument("habitId") { type = NavType.LongType })
            ) { backStackEntry ->
                val habitId = backStackEntry.arguments?.getLong("habitId") ?: return@composable
                val detailViewModel: HabitDetailViewModel = viewModel(
                    factory = HabitDetailViewModel.factory(
                        habitId = habitId,
                        habitRepository = appContainer.habitRepository,
                        userPreferencesRepository = appContainer.userPreferencesRepository,
                        reminderScheduler = appContainer.reminderScheduler
                    )
                )
                HabitDetailScreen(
                    viewModel = detailViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
