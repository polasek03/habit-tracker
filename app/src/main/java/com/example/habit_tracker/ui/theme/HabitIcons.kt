package com.example.habit_tracker.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

data class HabitIconOption(
    val name: String,
    val label: String,
    val icon: ImageVector
)

object HabitIcons {
    val options: List<HabitIconOption> = listOf(
        HabitIconOption("check_circle", "Check", Icons.Rounded.CheckCircle),
        HabitIconOption("fitness_center", "Workout", Icons.Rounded.FitnessCenter),
        HabitIconOption("directions_run", "Run", Icons.AutoMirrored.Rounded.DirectionsRun),
        HabitIconOption("self_improvement", "Meditate", Icons.Rounded.SelfImprovement),
        HabitIconOption("menu_book", "Read", Icons.AutoMirrored.Rounded.MenuBook),
        HabitIconOption("water_drop", "Water", Icons.Rounded.WaterDrop),
        HabitIconOption("bedtime", "Sleep", Icons.Rounded.Bedtime),
        HabitIconOption("restaurant", "Eat", Icons.Rounded.Restaurant),
        HabitIconOption("code", "Code", Icons.Rounded.Code),
        HabitIconOption("brush", "Art", Icons.Rounded.Brush),
        HabitIconOption("music_note", "Music", Icons.Rounded.MusicNote),
        HabitIconOption("school", "Study", Icons.Rounded.School),
        HabitIconOption("work", "Work", Icons.Rounded.Work),
        HabitIconOption("savings", "Save", Icons.Rounded.Savings),
        HabitIconOption("favorite", "Health", Icons.Rounded.Favorite),
        HabitIconOption("cleaning_services", "Clean", Icons.Rounded.CleaningServices),
        HabitIconOption("pets", "Pets", Icons.Rounded.Pets),
        HabitIconOption("local_cafe", "Coffee", Icons.Rounded.LocalCafe),
        HabitIconOption("medication", "Meds", Icons.Rounded.Medication),
        HabitIconOption("bolt", "Energy", Icons.Rounded.Bolt)
    )

    private val iconsByName: Map<String, ImageVector> = options.associate { it.name to it.icon }

    fun iconFor(name: String): ImageVector = iconsByName[name] ?: Icons.Rounded.CheckCircle
}
