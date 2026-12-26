package com.example.habit_tracker.ui.screens.today.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.ui.theme.HabitColorPresets
import com.example.habit_tracker.ui.theme.HabitIcons
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val AllDays: Set<DayOfWeek> = DayOfWeek.entries.toSet()
private val WeekdayDays: Set<DayOfWeek> = setOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY
)
private val WeekendDays: Set<DayOfWeek> = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

private val DayLabels: List<Pair<DayOfWeek, String>> = listOf(
    DayOfWeek.MONDAY to "M",
    DayOfWeek.TUESDAY to "T",
    DayOfWeek.WEDNESDAY to "W",
    DayOfWeek.THURSDAY to "T",
    DayOfWeek.FRIDAY to "F",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "S"
)

private val ReminderTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

private fun formatInitialTargetValue(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitSheet(
    existingHabit: Habit?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        colorHex: Long,
        scheduledDays: Set<DayOfWeek>,
        reminderTime: LocalTime?,
        iconName: String,
        type: HabitType,
        targetValue: Double,
        unit: String,
        weeklyTarget: Int?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var name by remember(existingHabit) { mutableStateOf(existingHabit?.name.orEmpty()) }
    var description by remember(existingHabit) { mutableStateOf(existingHabit?.description.orEmpty()) }
    var habitType by remember(existingHabit) {
        mutableStateOf(existingHabit?.type ?: HabitType.YES_NO)
    }
    var targetValueText by remember(existingHabit) {
        mutableStateOf(
            if (existingHabit != null && existingHabit.type == HabitType.MEASURABLE) {
                formatInitialTargetValue(existingHabit.targetValue)
            } else {
                ""
            }
        )
    }
    var unit by remember(existingHabit) { mutableStateOf(existingHabit?.unit.orEmpty()) }
    var isWeeklyGoal by remember(existingHabit) {
        mutableStateOf(existingHabit?.weeklyTarget != null)
    }
    var selectedWeeklyTarget by remember(existingHabit) {
        mutableIntStateOf(existingHabit?.weeklyTarget ?: 3)
    }
    var selectedColorHex by remember(existingHabit) {
        mutableLongStateOf(existingHabit?.colorHex ?: HabitColorPresets.first())
    }
    var selectedIconName by remember(existingHabit?.id) {
        mutableStateOf(existingHabit?.iconName ?: "check_circle")
    }
    var selectedDays by remember(existingHabit) {
        mutableStateOf(existingHabit?.scheduledDays ?: AllDays)
    }
    var reminderEnabled by remember(existingHabit) {
        mutableStateOf(existingHabit?.reminderTime != null)
    }
    var reminderTime by remember(existingHabit) {
        mutableStateOf(existingHabit?.reminderTime ?: LocalTime.of(9, 0))
    }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var targetValueError by remember { mutableStateOf(false) }
    var daysError by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderEnabled = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (existingHabit == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (nameError && it.isNotBlank()) nameError = false
                },
                label = { Text("Name") },
                placeholder = { Text("e.g., Read 20 minutes") },
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Name is required") }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                placeholder = { Text("Short note or goal") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Habit Type",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val typeOptions = listOf(HabitType.YES_NO to "Yes / No", HabitType.MEASURABLE to "Measurable")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    typeOptions.forEachIndexed { index, (type, label) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = typeOptions.size
                            ),
                            onClick = {
                                habitType = type
                                if (type == HabitType.YES_NO) targetValueError = false
                            },
                            selected = habitType == type,
                            label = { Text(label) }
                        )
                    }
                }

                if (habitType == HabitType.MEASURABLE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = targetValueText,
                            onValueChange = {
                                targetValueText = it
                                if (targetValueError) {
                                    val parsed = it.toDoubleOrNull()
                                    if (parsed != null && parsed > 0.0) targetValueError = false
                                }
                            },
                            label = { Text("Daily Target") },
                            placeholder = { Text("e.g. 8") },
                            singleLine = true,
                            isError = targetValueError,
                            supportingText = if (targetValueError) {
                                { Text("Enter > 0") }
                            } else {
                                null
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            placeholder = { Text("e.g. glasses, min, pages") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val scheduleOptions = listOf(false to "Specific Days", true to "Times / Week")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    scheduleOptions.forEachIndexed { index, (weekly, label) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = scheduleOptions.size
                            ),
                            onClick = {
                                isWeeklyGoal = weekly
                                if (weekly) daysError = false
                            },
                            selected = isWeeklyGoal == weekly,
                            label = { Text(label) }
                        )
                    }
                }

                if (!isWeeklyGoal) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedDays == AllDays,
                            onClick = {
                                selectedDays = AllDays
                                daysError = false
                            },
                            label = { Text("Every day") }
                        )
                        FilterChip(
                            selected = selectedDays == WeekdayDays,
                            onClick = {
                                selectedDays = WeekdayDays
                                daysError = false
                            },
                            label = { Text("Weekdays") }
                        )
                        FilterChip(
                            selected = selectedDays == WeekendDays,
                            onClick = {
                                selectedDays = WeekendDays
                                daysError = false
                            },
                            label = { Text("Weekends") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayLabels.forEach { (day, label) ->
                            val isSelected = day in selectedDays
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                    .clickable {
                                        val updated = if (isSelected) {
                                            selectedDays - day
                                        } else {
                                            selectedDays + day
                                        }
                                        selectedDays = updated
                                        if (daysError && updated.isNotEmpty()) daysError = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    if (daysError) {
                        Text(
                            text = "Select at least one day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (1..7).forEach { count ->
                            val isSelected = count == selectedWeeklyTarget
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                    .clickable { selectedWeeklyTarget = count },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = if (selectedWeeklyTarget == 1) {
                            "Complete 1 time any day of the week"
                        } else {
                            "Complete $selectedWeeklyTarget times any day of the week"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HabitColorPresets.forEach { colorHex ->
                        val isSelected = colorHex == selectedColorHex
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(colorHex))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColorHex = colorHex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HabitIcons.options.forEach { option ->
                        val isSelected = option.name == selectedIconName
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) {
                                        Color(selectedColorHex)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .clickable { selectedIconName = option.name },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (isSelected) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Reminder",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                reminderEnabled = false
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPermission) {
                                    reminderEnabled = true
                                } else {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                }
                            } else {
                                reminderEnabled = true
                            }
                        }
                    )
                }

                if (reminderEnabled) {
                    OutlinedCard(
                        onClick = { showTimePickerDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Reminder time",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = reminderTime.format(ReminderTimeFormatter),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.size(8.dp))
                Button(
                    onClick = {
                        val hasNameError = name.isBlank()
                        val hasDaysError = !isWeeklyGoal && selectedDays.isEmpty()
                        val parsedTarget = targetValueText.toDoubleOrNull()
                        val hasTargetError = habitType == HabitType.MEASURABLE &&
                            (parsedTarget == null || parsedTarget <= 0.0)
                        nameError = hasNameError
                        daysError = hasDaysError
                        targetValueError = hasTargetError
                        if (!hasNameError && !hasDaysError && !hasTargetError) {
                            val finalDays = if (isWeeklyGoal) AllDays else selectedDays
                            val finalWeeklyTarget = if (isWeeklyGoal) selectedWeeklyTarget else null
                            val finalTarget = if (habitType == HabitType.MEASURABLE) {
                                parsedTarget ?: 1.0
                            } else {
                                1.0
                            }
                            val finalUnit = if (habitType == HabitType.MEASURABLE) unit.trim() else ""
                            onSave(
                                name.trim(),
                                description.trim(),
                                selectedColorHex,
                                finalDays,
                                if (reminderEnabled) reminderTime else null,
                                selectedIconName,
                                habitType,
                                finalTarget,
                                finalUnit,
                                finalWeeklyTarget
                            )
                        }
                    }
                ) {
                    Text(if (existingHabit == null) "Create" else "Save")
                }
            }
        }
    }

    if (showTimePickerDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = reminderTime.hour,
            initialMinute = reminderTime.minute
        )
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text(text = "Select reminder time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        reminderTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        showTimePickerDialog = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
