package com.example.ui.screens.motiva

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.MotivaMessageEntity
import com.example.motiva.MotivaCoachingMode
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MotivaConnectionStatus
import com.example.ui.viewmodel.MotivaUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotivaChatScreen(
    state: MotivaUiState,
    onDraftChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onRegenerate: () -> Unit,
    onSelectMode: (MotivaCoachingMode) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onStartVoiceCapture: () -> Unit,
    onStopVoiceCapture: () -> Unit,
    onSpeakMessage: (MotivaMessageEntity) -> Unit,
    onPauseResumeSpeech: () -> Unit,
    onStopSpeech: () -> Unit,
    onOpenVoiceMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowFeedback: (String) -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val semantics = LocalSemanticColors.current
    val listState = rememberLazyListState()

    var showHistorySheet by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceCapture()
        } else {
            onShowFeedback("Microphone permission denied. You can continue typing anytime.")
        }
    }

    fun requestOrStartVoice() {
        if (state.voiceInput.isListening) {
            onStopVoiceCapture()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onStartVoiceCapture()
        } else {
            showMicRationale = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopVoiceCapture()
            onStopSpeech()
        }
    }

    LaunchedEffect(state.messages.size, state.streamingModelText) {
        val total = state.messages.size + if (state.isStreaming) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val (statusLabel, statusColor) = when (state.connectionStatus) {
        MotivaConnectionStatus.READY -> "Ready" to semantics.verified
        MotivaConnectionStatus.CONNECTING -> "Thinking" to semantics.warning
        MotivaConnectionStatus.STREAMING -> "Responding" to MaterialTheme.colorScheme.secondary
        MotivaConnectionStatus.ERROR -> "Offline / Retry" to semantics.alert
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("motiva_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                MotivaAvatarOrb(size = 38.dp, isActive = state.isStreaming)
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Motiva AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(label = statusLabel, color = statusColor)
                }
                IconButton(
                    onClick = onOpenVoiceMode,
                    modifier = Modifier.testTag("motiva_open_voice_button")
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = "Voice conversation mode")
                }
                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier.testTag("motiva_history_button")
                ) {
                    Icon(Icons.Rounded.History, contentDescription = "Chat history")
                }
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("motiva_new_chat_button")
                ) {
                    Icon(Icons.Rounded.AddComment, contentDescription = "New chat")
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("motiva_settings_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Motiva AI settings")
                }
            }
        }

        // Coaching mode chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MotivaCoachingMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.selectedMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.title) },
                    modifier = Modifier.testTag("motiva_mode_${mode.id.lowercase()}")
                )
            }
        }

        // Error banner (real transparent errors, no fake fallback replies)
        state.errorBanner?.let { err ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.medium,
                color = semantics.alert.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, semantics.alert.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        onDismissError()
                        if (state.messages.any { it.role == "user" }) onRegenerate()
                    }) {
                        Text("Retry")
                    }
                }
            }
        }

        // Messages area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.messages.isEmpty() && !state.isStreaming) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GlassCard(highlightBorder = true) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MotivaAvatarOrb(size = 76.dp, isActive = true)
                                Text(
                                    text = "${state.selectedMode.title} Coach",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = state.greetingMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = "Try asking (Bangla, English, or mixed):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    val starters = listOf(
                        state.selectedMode.samplePrompt,
                        "আজকে সারাদিন নষ্ট করে ফেলেছি, এখন কী করব?",
                        "Give me a strict 15-minute reset plan right now."
                    )
                    starters.forEach { prompt ->
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSend(prompt) }
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = stringResource(R.string.motiva_ai_safety_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = state.messages,
                        key = { _, msg -> msg.id }
                    ) { index, msg ->
                        val isLatestModel = msg.role == "model" &&
                            index == state.messages.lastIndex &&
                            !state.isStreaming
                        val isPlayingThis = state.voiceOutput.activeMessageId == msg.id &&
                            (state.voiceOutput.isSpeaking || state.voiceOutput.isPaused)

                        MessageBubble(
                            message = msg,
                            isLatestModel = isLatestModel,
                            isSpeakingThis = isPlayingThis && state.voiceOutput.isSpeaking,
                            isPausedThis = isPlayingThis && state.voiceOutput.isPaused,
                            onCopy = {
                                clipboard.setText(AnnotatedString(msg.content))
                                onShowFeedback("Message copied")
                            },
                            onRegenerate = onRegenerate,
                            onSpeak = { onSpeakMessage(msg) },
                            onPauseResume = onPauseResumeSpeech,
                            onStopSpeak = onStopSpeech
                        )
                    }

                    if (state.isStreaming) {
                        item(key = "streaming_bubble") {
                            StreamingModelBubble(text = state.streamingModelText)
                        }
                    }
                }
            }
        }

        // Live voice transcript indicator
        if (state.voiceInput.isListening || state.voiceInput.errorMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            state.voiceInput.isListening && state.voiceInput.partialTranscript.isNotBlank() ->
                                "Listening: ${state.voiceInput.partialTranscript}"
                            state.voiceInput.isListening -> "Listening… speak in Bangla or English"
                            else -> state.voiceInput.errorMessage.orEmpty()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.voiceInput.isListening) {
                        TextButton(onClick = onStopVoiceCapture) {
                            Text("Stop")
                        }
                    }
                }
            }
        }

        // Bottom composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = ::requestOrStartVoice,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("motiva_mic_button")
                ) {
                    Icon(
                        imageVector = if (state.voiceInput.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (state.voiceInput.isListening) "Stop listening" else "Voice input",
                        tint = if (state.voiceInput.isListening) semantics.alert
                        else MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedTextField(
                    value = state.draftInput,
                    onValueChange = onDraftChange,
                    placeholder = { Text("Message Motiva AI…") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("motiva_chat_input")
                )
                IconButton(
                    onClick = { onSend(state.draftInput) },
                    enabled = state.draftInput.isNotBlank() && !state.isStreaming,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.draftInput.isNotBlank() && !state.isStreaming)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .testTag("motiva_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = if (state.draftInput.isNotBlank() && !state.isStreaming)
                            MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = { showMicRationale = false },
            title = { Text("Allow Microphone for Voice Input") },
            text = {
                Text(
                    "Motiva AI uses your microphone only while you actively tap the mic button or enter Voice Mode to transcribe speech. It never listens in the background."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showMicRationale = false
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Text("Allow & Speak")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicRationale = false }) { Text("Type Instead") }
            }
        )
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Chat History", style = MaterialTheme.typography.titleLarge)
                    if (state.conversations.isNotEmpty()) {
                        TextButton(onClick = { showClearConfirm = true }) {
                            Text("Clear All", color = semantics.alert)
                        }
                    }
                }
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search conversations") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.filteredConversations.isEmpty()) {
                    Text(
                        text = "No saved conversations yet. Chats are stored locally only on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    state.filteredConversations.forEach { conv ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (conv.id == state.activeConversationId)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectConversation(conv.id)
                                    showHistorySheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conv.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${MotivaCoachingMode.fromId(conv.coachingMode).title} • ${formatTimestamp(conv.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete chat")
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Motiva AI Chats?") },
            text = { Text("This permanently removes all local conversations from this device.") },
            confirmButton = {
                Button(onClick = {
                    showClearConfirm = false
                    showHistorySheet = false
                    onClearAllHistory()
                }) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MessageBubble(
    message: MotivaMessageEntity,
    isLatestModel: Boolean,
    isSpeakingThis: Boolean,
    isPausedThis: Boolean,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onSpeak: () -> Unit,
    onPauseResume: () -> Unit,
    onStopSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy message",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isUser) {
                if (isSpeakingThis || isPausedThis) {
                    IconButton(onClick = onPauseResume) {
                        Icon(
                            imageVector = if (isSpeakingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isSpeakingThis) "Pause voice" else "Resume voice",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = onStopSpeak) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop voice",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    IconButton(onClick = onSpeak) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Read aloud",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isLatestModel) {
                    IconButton(onClick = onRegenerate) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Regenerate reply",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingModelBubble(text: String) {
    val pulse = rememberInfiniteTransition(label = "typing")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "dot_alpha"
    )
    Surface(
        shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = Modifier.widthIn(max = 520.dp)
    ) {
        if (text.isBlank()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Thinking…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}
