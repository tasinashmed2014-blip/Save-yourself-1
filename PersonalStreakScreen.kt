package com.example.ui.screens.streak

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.streak.StreakDateCalculator
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.PersonalStreakUiState

@Composable
fun PersonalStreakScreen(
    state: PersonalStreakUiState,
    onStartTracking: (Int) -> String?,
    onUpdateGoalDays: (Int) -> String?,
    onUpdateLastResetDate: (Long) -> String?,
    onFreshStartReset: (String) -> Unit,
    onToggleTodayCheckIn: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCycleMotivation: () -> Unit,
    onDeletePeriod: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current

    var showEditGoalDialog by remember { mutableStateOf(false) }
    var showFreshStartDialog by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf<String?>(null) }

    fun openResetDatePicker() {
        val seedDay = if (state.lastResetEpochDay >= 0L) state.lastResetEpochDay else state.todayEpochDay
        val seedYmd = StreakDateCalculator.toYmd(seedDay)
        DatePickerDialog(
            context,
            { _, year, month0Based, dayOfMonth ->
                val chosen = StreakDateCalculator.epochDayOf(year, month0Based + 1, dayOfMonth)
                dateError = onUpdateLastResetDate(chosen)
            },
            seedYmd.year,
            seedYmd.month - 1,
            seedYmd.day
        ).apply {
            datePicker.maxDate = StreakDateCalculator.epochDayToPickerMillis(state.todayEpochDay)
        }.show()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Personal Streak",
            subtitle = "Private habit & wellbeing tracker",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { showEditGoalDialog = true },
                    modifier = Modifier.testTag("streak_edit_goal_action")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit personal goal")
                }
            }
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Privacy Guarantee Banner
                item {
                    GlassCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Private & local only — never uploaded, never shown to Trusted Adults, and never sent in notifications.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Hero Animated Counter Card
                item {
                    GlassCard(highlightBorder = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedStreakHeroRing(
                                currentDays = state.currentStreakDays,
                                goalDays = state.goalDays,
                                goalProgress = state.goalProgress
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (!state.configured) {
                                Text(
                                    text = "Begin when you're ready",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Track days voluntarily toward your own goal with zero pressure or judgment.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { onStartTracking(state.goalDays) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("streak_start_button")
                                ) {
                                    Text("Start Personal Streak (${state.goalDays}-Day Goal)")
                                }
                            } else {
                                LinearProgressIndicator(
                                    progress = { state.goalProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${state.goalPercent}% of ${state.goalDays}-day goal",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = if (state.daysRemaining == 0) "Goal reached!"
                                        else "${state.daysRemaining}d remaining",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (state.daysRemaining == 0) semantics.verified
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onToggleTodayCheckIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("streak_checkin_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (state.isTodayCheckedIn) "Checked In Today" else "Mark Today Complete")
                                }
                            }
                        }
                    }
                }

                // Summary Metrics Grid
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniStatCard("Total Days", state.totalCompletedDays.toString(), "Completed", Modifier.weight(1f))
                        MiniStatCard("Best Run", "${state.longestStreakDays}d", "Personal high", Modifier.weight(1f))
                        MiniStatCard("Milestones", "${state.earnedMilestonesCount}", "Earned", Modifier.weight(1f))
                    }
                }

                // Key Dates & Management Controls
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Goal Start Date", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(StreakDateCalculator.formatShortDate(state.goalStartEpochDay), style = MaterialTheme.typography.titleSmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Last Reset Date", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(StreakDateCalculator.formatShortDate(state.lastResetEpochDay), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        if (dateError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(dateError!!, style = MaterialTheme.typography.bodySmall, color = semantics.alert)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditGoalDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("streak_edit_goal_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Goal")
                            }
                            OutlinedButton(
                                onClick = ::openResetDatePicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("streak_pick_date_button")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Set Date")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showFreshStartDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("streak_fresh_start_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Fresh Today")
                        }
                    }
                }

                // Supportive Message Card
                item {
                    GlassCard(onClick = onCycleMotivation) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Encouragement", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Next encouraging message",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "“${state.motivationMessage}”",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Weekly Calendar
                item {
                    WeeklyCalendarCard(
                        weekDays = state.weekDays,
                        todayEpochDay = state.todayEpochDay,
                        checkedInDays = state.checkedInDays,
                        activeResetEpochDay = state.lastResetEpochDay,
                        configured = state.configured,
                        onToggleToday = onToggleTodayCheckIn
                    )
                }

                // Monthly Progress History Calendar
                item {
                    SectionHeader(title = "Monthly Progress History")
                }
                item {
                    MonthlyCalendarCard(
                        year = state.calendarYear,
                        month = state.calendarMonth,
                        cells = state.monthGrid,
                        onPrevMonth = onPrevMonth,
                        onNextMonth = onNextMonth
                    )
                }

                // Milestone Achievements
                item {
                    SectionHeader(title = "Personal Milestones")
                }
                item {
                    MilestonesSection(currentDays = state.currentStreakDays)
                }

                // Previous Progress History
                item {
                    SectionHeader(title = "Previous Progress")
                }
                if (state.periods.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.History,
                            title = "No archived runs yet",
                            message = "Whenever you choose a fresh start, your previous progress stays saved privately here so every effort is honored."
                        )
                    }
                } else {
                    items(state.periods, key = { it.id }) { period ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${period.completedDays} day${if (period.completedDays == 1) "" else "s"}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        StatusPill(
                                            label = "Goal ${period.goalDays}d",
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${StreakDateCalculator.formatShortDate(period.startEpochDay)} → ${StreakDateCalculator.formatShortDate(period.endEpochDay)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (period.note.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = period.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeletePeriod(period.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove archived period")
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showEditGoalDialog) {
        EditGoalDialog(
            currentGoalDays = state.goalDays,
            onDismiss = { showEditGoalDialog = false },
            onSave = { newGoal ->
                val err = if (state.configured) onUpdateGoalDays(newGoal) else onStartTracking(newGoal)
                if (err == null) showEditGoalDialog = false
                err
            }
        )
    }

    if (showFreshStartDialog) {
        FreshStartDialog(
            currentStreakDays = state.currentStreakDays,
            onDismiss = { showFreshStartDialog = false },
            onConfirm = { note ->
                onFreshStartReset(note)
                showFreshStartDialog = false
            }
        )
    }
}

@Composable
private fun MiniStatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditGoalDialog(
    currentGoalDays: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> String?
) {
    var input by remember { mutableStateOf(currentGoalDays.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    val presets = listOf(7, 14, 30, 60, 90, 180, 365)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Personal Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Choose a realistic timeframe that supports your routine and wellbeing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = input == preset.toString(),
                            onClick = {
                                input = preset.toString()
                                error = null
                            },
                            label = { Text("${preset}d") }
                        )
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { value ->
                        if (value.length <= 4 && value.all { it.isDigit() }) {
                            input = value
                            error = null
                        }
                    },
                    label = { Text("Goal duration (days)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("streak_goal_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = input.toIntOrNull()
                    if (parsed == null) {
                        error = "Enter a valid number of days."
                    } else {
                        error = onSave(parsed)
                    }
                },
                modifier = Modifier.testTag("streak_goal_save_button")
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FreshStartDialog(
    currentStreakDays: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a Fresh Start") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Setbacks happen—restarting is not failure. Your current run ($currentStreakDays day${if (currentStreakDays == 1) "" else "s"}) will be saved privately in your history before beginning fresh today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional private reflection") },
                    placeholder = { Text("What helped you during this run?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("streak_reset_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                modifier = Modifier.testTag("streak_confirm_reset_button")
            ) {
                Text("Save & Start Fresh")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
