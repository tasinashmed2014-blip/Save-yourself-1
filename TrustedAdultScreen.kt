package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.PinPromptDialog
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState

@Composable
fun TrustedAdultScreen(
    uiState: MainUiState,
    onSetupGuardian: (String, String, Boolean, Boolean) -> String?,
    onUpdateRules: (Boolean, Boolean) -> Unit,
    onVerifyGuardianPin: (String) -> Boolean,
    onRemoveGuardian: () -> Unit,
    onBack: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var consentChecked by remember { mutableStateOf(false) }
    var approveBlocklist by remember(uiState.settings.guardianApproveBlocklist) {
        mutableStateOf(uiState.settings.guardianApproveBlocklist)
    }
    var approveSettings by remember(uiState.settings.guardianApproveSettings) {
        mutableStateOf(uiState.settings.guardianApproveSettings)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showRemoveDialog by remember { mutableStateOf(false) }
    var removeError by remember { mutableStateOf<String?>(null) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_guardian_trust_1798492234725)
    } else null

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Trusted Adult Setup",
            subtitle = "Transparent shared accountability",
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 660.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AsyncImage(
                        model = R.drawable.img_guardian_trust_1798492234725,
                        contentDescription = "Trusted adult partnership illustration",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7f)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }

                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Connection Status", style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                label = if (uiState.settings.guardianEnabled) "Connected" else "Not Set Up",
                                color = if (uiState.settings.guardianEnabled) semantics.verified else MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (uiState.settings.guardianEnabled) {
                                "${uiState.settings.guardianName} participates transparently in approving selected changes. No browsing history is ever shared or transmitted."
                            } else {
                                "Optional support: a parent, mentor, or trusted adult creates their own separate PIN right here with you. Save Yourself never secretly monitors or remotely controls your device."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (uiState.settings.guardianEnabled) {
                    item {
                        GlassCard(highlightBorder = true) {
                            Text("Active Guardian Permissions", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            ToggleRow(
                                title = "Approve exception domains",
                                subtitle = "Require guardian PIN to approve new allowlist entries",
                                checked = uiState.settings.guardianApproveBlocklist,
                                onCheckedChange = {
                                    onUpdateRules(it, uiState.settings.guardianApproveSettings)
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            ToggleRow(
                                title = "Approve protection setting changes",
                                subtitle = "Require guardian PIN before changing DNS provider",
                                checked = uiState.settings.guardianApproveSettings,
                                onCheckedChange = {
                                    onUpdateRules(uiState.settings.guardianApproveBlocklist, it)
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    removeError = null
                                    showRemoveDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guardian_disconnect_button")
                            ) {
                                Text("Disconnect Trusted Adult")
                            }
                        }
                    }
                } else {
                    item {
                        GlassCard {
                            Text("Set Up With Your Trusted Adult", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    errorMsg = null
                                },
                                label = { Text("Trusted Adult's Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guardian_name_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = pin,
                                onValueChange = {
                                    if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                        pin = it
                                        errorMsg = null
                                    }
                                },
                                label = { Text("Guardian PIN (4–6 digits)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guardian_pin_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = confirmPin,
                                onValueChange = {
                                    if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                        confirmPin = it
                                        errorMsg = null
                                    }
                                },
                                label = { Text("Confirm Guardian PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                isError = errorMsg != null,
                                supportingText = errorMsg?.let { { Text(it) } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guardian_confirm_pin_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ToggleRow(
                                title = "Approve exception domains",
                                subtitle = "Allowlist requests wait for guardian PIN",
                                checked = approveBlocklist,
                                onCheckedChange = { approveBlocklist = it }
                            )
                            ToggleRow(
                                title = "Approve protection changes",
                                subtitle = "Confirm DNS provider switches with guardian PIN",
                                checked = approveSettings,
                                onCheckedChange = { approveSettings = it }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = consentChecked,
                                    onCheckedChange = { consentChecked = it },
                                    modifier = Modifier.testTag("guardian_consent_checkbox")
                                )
                                Text(
                                    text = "Both participants understand this is a transparent local support tool, not hidden monitoring.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    when {
                                        !consentChecked -> errorMsg = "Confirm mutual participation first."
                                        pin != confirmPin -> errorMsg = "Guardian PIN entries do not match."
                                        else -> {
                                            val err = onSetupGuardian(name, pin, approveBlocklist, approveSettings)
                                            if (err != null) {
                                                errorMsg = err
                                            } else {
                                                name = ""
                                                pin = ""
                                                confirmPin = ""
                                                consentChecked = false
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guardian_save_button")
                            ) {
                                Text("Complete Trusted Adult Setup")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRemoveDialog) {
        PinPromptDialog(
            title = "Disconnect Trusted Adult",
            description = "Enter ${uiState.settings.guardianName}'s PIN to disconnect transparently.",
            errorMessage = removeError,
            onDismiss = { showRemoveDialog = false },
            onSubmit = { entered ->
                if (onVerifyGuardianPin(entered)) {
                    onRemoveGuardian()
                    showRemoveDialog = false
                } else {
                    removeError = "Incorrect guardian PIN."
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
