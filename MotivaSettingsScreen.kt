package com.example.ui.screens.motiva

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.motiva.MotivaCoachingMode
import com.example.motiva.MotivaEmojiPref
import com.example.motiva.MotivaLanguagePref
import com.example.motiva.MotivaResponseLength
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MotivaUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotivaSettingsScreen(
    state: MotivaUiState,
    onUpdateLanguage: (MotivaLanguagePref) -> Unit,
    onUpdateMode: (MotivaCoachingMode) -> Unit,
    onUpdateResponseLength: (String) -> Unit,
    onUpdateEmojiFrequency: (String) -> Unit,
    onUpdateVoiceSpeed: (Float) -> Unit,
    onUpdateVoiceName: (String) -> Unit,
    onUpdateContextualEnabled: (Boolean) -> Unit,
    onSaveOptionalGoal: (String, Boolean) -> Unit,
    onClearAllHistory: () -> Unit,
    onBack: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    var goalText by remember(state.settings.motivaOptionalGoal) {
        mutableStateOf(state.settings.motivaOptionalGoal)
    }
    var goalConsent by remember(state.settings.motivaGoalConsent) {
        mutableStateOf(state.settings.motivaGoalConsent)
    }
    var speedSlider by remember(state.settings.motivaVoiceSpeed) {
        mutableFloatStateOf(state.settings.motivaVoiceSpeed)
    }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Motiva AI Settings",
            subtitle = "Coaching tone, language, voice & privacy",
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard {
                        Text("Preferred Language", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MotivaLanguagePref.entries.forEach { pref ->
                                FilterChip(
                                    selected = state.settings.motivaLanguage == pref.id,
                                    onClick = { onUpdateLanguage(pref) },
                                    label = { Text(pref.label) }
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("Default Coaching Mode", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MotivaCoachingMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.settings.motivaCoachingMode == mode.id,
                                    onClick = { onUpdateMode(mode) },
                                    label = { Text(mode.title) }
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("Response Length", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MotivaResponseLength.entries.forEach { len ->
                                FilterChip(
                                    selected = state.settings.motivaResponseLength == len.id,
                                    onClick = { onUpdateResponseLength(len.id) },
                                    label = { Text(len.label) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Emoji Frequency", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MotivaEmojiPref.entries.forEach { pref ->
                                FilterChip(
                                    selected = state.settings.motivaEmojiFrequency == pref.id,
                                    onClick = { onUpdateEmojiFrequency(pref.id) },
                                    label = { Text(pref.label) }
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("Voice Output Settings", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Speech speed: ${"%.1f".format(speedSlider)}x",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = speedSlider,
                            onValueChange = { speedSlider = it },
                            onValueChangeFinished = { onUpdateVoiceSpeed(speedSlider) },
                            valueRange = 0.6f..1.6f
                        )
                        if (state.voiceOutput.availableVoices.isNotEmpty()) {
                            Text("Voice Selector", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = state.settings.motivaVoiceName.isBlank(),
                                    onClick = { onUpdateVoiceName("") },
                                    label = { Text("Auto") }
                                )
                                state.voiceOutput.availableVoices.take(6).forEach { voice ->
                                    FilterChip(
                                        selected = state.settings.motivaVoiceName == voice.name,
                                        onClick = { onUpdateVoiceName(voice.name) },
                                        label = { Text(voice.label) }
                                    )
                                }
                            }
                        }
                        state.voiceOutput.statusNote?.let { note ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.warning
                            )
                        }
                    }
                }

                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Contextual Reminders", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Show local Motiva AI check-in notes on Dashboard & Focus screens.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.settings.motivaContextualEnabled,
                                onCheckedChange = onUpdateContextualEnabled
                            )
                        }
                    }
                }

                item {
                    GlassCard(highlightBorder = true) {
                        Text("Optional Non-Sensitive Goal", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Example: \"Study 2 hours daily\" or \"Sleep before 11 PM\". Only shared with Gemini AI when you explicitly turn on the consent toggle below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = goalText,
                            onValueChange = { if (it.length <= 180) goalText = it },
                            label = { Text("Personal focus goal (optional)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("motiva_optional_goal_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Allow sending this goal to Gemini AI",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = goalConsent,
                                onCheckedChange = { goalConsent = it },
                                modifier = Modifier.testTag("motiva_goal_consent_switch")
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onSaveOptionalGoal(goalText, goalConsent) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Goal Preference")
                        }
                    }
                }

                item { SectionHeader(title = "Privacy & Safety") }
                item {
                    GlassCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = stringResource(R.string.motiva_ai_privacy_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = semantics.warning)
                            Text(
                                text = stringResource(R.string.motiva_ai_safety_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("motiva_clear_history_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = semantics.alert)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Text("  Clear All Chat History")
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Delete All Conversations?") },
            text = { Text("This clears all saved Motiva AI messages from local storage.") },
            confirmButton = {
                Button(onClick = {
                    showClearDialog = false
                    onClearAllHistory()
                }) { Text("Delete All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}
