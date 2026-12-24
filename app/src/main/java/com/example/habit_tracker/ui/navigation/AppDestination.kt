package com.example.habit_tracker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    Today(
        route = "today",
        label = "Today",
        icon = Icons.Rounded.CheckCircle
    ),
    Stats(
        route = "stats",
        label = "Stats",
        icon = Icons.Rounded.GridView
    ),
    Settings(
        route = "settings",
        label = "Settings",
        icon = Icons.Rounded.Settings
    )
}
