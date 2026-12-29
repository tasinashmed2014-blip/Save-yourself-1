package com.example.ui.screens.motiva

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MotivaUiState

@Composable
fun MotivaVoiceScreen(
    state: MotivaUiState,
    onStartSpeakingTurn: () -> Unit,
    onStopListening: () -> Unit,
    onToggleMute: () -> Unit,
    onStopSpeech: () -> Unit,
    onSwitchToText: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current
    var showMicRationale by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartSpeakingTurn()
    }

    fun triggerMic() {
        if (state.voiceInput.isListening) {
            onStopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) onStartSpeakingTurn() else showMicRationale = true
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopListening()
            onStopSpeech()
        }
    }

    val targetScale = when {
        state.voiceInput.isListening -> 1.05f + (state.voiceInput.rmsLevel * 0.25f)
        state.voiceOutput.isSpeaking -> 1.14f
        state.isStreaming -> 1.08f
        else -> 1.0f
    }
    val orbScale by animateFloatAsState(targetValue = targetScale, label = "voice_orb_scale")

    val (statusLabel, statusColor) = when {
        state.voiceInput.isListening -> "Listening…" to semantics.verified
        state.isStreaming -> "Thinking…" to semantics.warning
        state.voiceOutput.isSpeaking -> "Speaking…" to MaterialTheme.colorScheme.secondary
        else -> "Tap mic to speak" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val latestModelReply = state.streamingModelText.ifBlank {
        state.messages.lastOrNull { it.role == "model" }?.content.orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Motiva Voice Mode",
            subtitle = "Turn-based Bangla & English coach",
            onBack = onBack
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatusPill(label = statusLabel, color = statusColor)
                    Spacer(modifier = Modifier.height(6.dp))
                    MotivaAvatarOrb(
                        size = 148.dp,
                        isActive = state.voiceInput.isListening || state.voiceOutput.isSpeaking || state.isStreaming,
                        pulseScale = orbScale
                    )
                    Text(
                        text = state.selectedMode.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                // Live transcript & latest spoken response
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (state.voiceInput.partialTranscript.isNotBlank()) {
                        Text(
                            text = "You: ${state.voiceInput.partialTranscript}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = latestModelReply.ifBlank {
                            state.greetingMessage
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Start,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                    state.voiceOutput.statusNote?.let { note ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.warning
                        )
                    }
                    state.voiceInput.errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.alert
                        )
                    }
                }

                // Controls
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("motiva_voice_mute_button")
                        ) {
                            Icon(
                                imageVector = if (state.voiceMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = if (state.voiceMuted) "Unmute AI voice" else "Mute AI voice"
                            )
                        }
                        Button(
                            onClick = ::triggerMic,
                            modifier = Modifier
                                .height(60.dp)
                                .widthIn(min = 160.dp)
                                .testTag("motiva_voice_mic_button"),
                            colors = if (state.voiceInput.isListening)
                                ButtonDefaults.buttonColors(containerColor = semantics.alert)
                            else ButtonDefaults.buttonColors()
                        ) {
                            Icon(
                                imageVector = if (state.voiceInput.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (state.voiceInput.isListening) "Stop" else "Speak")
                        }
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("motiva_voice_end_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End voice mode",
                                tint = semantics.alert
                            )
                        }
                    }
                    OutlinedButton(onClick = onSwitchToText) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Switch to Text Chat")
                    }
                }
            }
        }
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = { showMicRationale = false },
            title = { Text("Enable Voice Conversation") },
            text = {
                Text(
                    "Save Yourself needs microphone permission only when you press Speak. Audio is never recorded in the background, and TTS automatically pauses while you speak."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showMicRationale = false
                    launcher.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Text("Allow Microphone")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicRationale = false }) { Text("Cancel") }
            }
        )
    }
}
