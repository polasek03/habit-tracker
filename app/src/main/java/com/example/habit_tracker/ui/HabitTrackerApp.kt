package com.example.habit_tracker.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.habit_tracker.data.backup.HabitBackupManager
import com.example.habit_tracker.di.AppContainer
import com.example.habit_tracker.ui.navigation.AppDestination
import com.example.habit_tracker.ui.screens.detail.HabitDetailScreen
import com.example.habit_tracker.ui.screens.detail.HabitDetailViewModel
import com.example.habit_tracker.ui.screens.settings.SettingsScreen
import com.example.habit_tracker.ui.screens.settings.SettingsViewModel
import com.example.habit_tracker.ui.screens.stats.StatsScreen
import com.example.habit_tracker.ui.screens.stats.StatsViewModel
import com.example.habit_tracker.ui.screens.today.TodayScreen
import com.example.habit_tracker.ui.screens.today.TodayViewModel

@Composable
fun HabitTrackerApp(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route in AppDestination.entries.map { it.route }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    AppDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = {
                                Text(text = destination.label)
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Today.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(AppDestination.Today.route) {
                val todayViewModel: TodayViewModel = viewModel(
                    factory = TodayViewModel.factory(
                        habitRepository = appContainer.habitRepository,
                        reminderScheduler = appContainer.reminderScheduler,
                        userPreferencesRepository = appContainer.userPreferencesRepository
                    )
                )
                TodayScreen(
                    viewModel = todayViewModel,
                    onHabitClick = { habitId -> navController.navigate("habit_detail/$habitId") }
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
            composable(AppDestination.Stats.route) {
                val statsViewModel: StatsViewModel = viewModel(
                    factory = StatsViewModel.factory(
                        habitRepository = appContainer.habitRepository,
                        userPreferencesRepository = appContainer.userPreferencesRepository
                    )
                )
                StatsScreen(viewModel = statsViewModel)
            }
            composable(AppDestination.Settings.route) {
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(
                        userPreferencesRepository = appContainer.userPreferencesRepository,
                        backupManager = HabitBackupManager(
                            appContainer.habitRepository,
                            appContainer.reminderScheduler
                        ),
                        habitRepository = appContainer.habitRepository,
                        reminderScheduler = appContainer.reminderScheduler
                    )
                )
                SettingsScreen(viewModel = settingsViewModel)
            }
        }
    }
}
