package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState

@Composable
fun FocusModeScreen(
    uiState: MainUiState,
    onSelectDuration: (Int) -> Unit,
    onStartTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSaveWellbeingPrefs: (Int, String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val timer = uiState.focusTimer
    val semantics = LocalSemanticColors.current
    val totalSeconds = (timer.selectedMinutes * 60).coerceAtLeast(1)
    val progress = 1f - (timer.remainingSeconds.toFloat() / totalSeconds.toFloat())
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val formatted = "%02d:%02d".format(mins, secs)

    var showPrefsEditor by remember { mutableStateOf(false) }
    var goalSlider by remember(uiState.settings.dailyFocusGoalMinutes) {
        mutableFloatStateOf(uiState.settings.dailyFocusGoalMinutes.toFloat())
    }
    var motivationInput by remember(uiState.settings.motivationMessage) {
        mutableStateOf(uiState.settings.motivationMessage)
    }

    val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
    val ringActive = MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Focus Mode",
            subtitle = "Calm digital wellbeing timer",
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 660.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (timer.completedBanner != null) {
                    item {
                        GlassCard(highlightBorder = true) {
                            StatusPill(label = "Achievement", color = semantics.verified)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(timer.completedBanner, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                // Timer Ring Card
                item {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 14.dp.toPx()
                                    val inset = stroke / 2f
                                    val arcSize = Size(size.width - stroke, size.height - stroke)
                                    drawArc(
                                        color = ringTrack,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = ringActive,
                                        startAngle = -90f,
                                        sweepAngle = (if (timer.isRunning) progress else 0.02f) * 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = formatted,
                                        style = MaterialTheme.typography.displayLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (timer.isRunning) "Staying present" else "Ready to begin",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10, 25, 45, 60).forEach { preset ->
                                    FilterChip(
                                        selected = timer.selectedMinutes == preset,
                                        onClick = { onSelectDuration(preset) },
                                        enabled = !timer.isRunning,
                                        label = { Text("${preset}m") },
                                        modifier = Modifier.testTag("focus_preset_$preset")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { if (timer.isRunning) onStopTimer() else onStartTimer() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("focus_start_stop_button")
                            ) {
                                Icon(
                                    imageVector = if (timer.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (timer.isRunning) "End Session" else "Start Focus Session")
                            }
                        }
                    }
                }

                // Supportive Reminder & Goal Card
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Daily Intention", style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill(
                                label = "${uiState.todayFocusMinutes}/${uiState.settings.dailyFocusGoalMinutes} min",
                                color = if (uiState.todayFocusMinutes >= uiState.settings.dailyFocusGoalMinutes)
                                    semantics.verified else MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "“${uiState.settings.motivationMessage}”",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Setbacks are part of growth. Pause, breathe, and begin your next calm minute whenever you're ready.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(onClick = { showPrefsEditor = !showPrefsEditor }) {
                            Icon(Icons.Rounded.Edit, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (showPrefsEditor) "Hide Editor" else "Customize Goal & Message")
                        }
                        if (showPrefsEditor) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Daily goal: ${goalSlider.toInt()} minutes",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = goalSlider,
                                onValueChange = { goalSlider = it },
                                valueRange = 15f..180f,
                                steps = 10
                            )
                            OutlinedTextField(
                                value = motivationInput,
                                onValueChange = { motivationInput = it },
                                label = { Text("Custom motivation message") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    onSaveWellbeingPrefs(goalSlider.toInt(), motivationInput)
                                    showPrefsEditor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Wellbeing Preferences")
                            }
                        }
                    }
                }
            }
        }
    }
}
