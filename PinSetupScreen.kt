package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.PinPromptDialog
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState

@Composable
fun PinSetupScreen(
    uiState: MainUiState,
    onSetupPin: (String) -> String?,
    onVerifyPin: (String) -> Pair<Boolean, String?>,
    onVerifyGuardianPin: (String) -> Boolean,
    onRemovePin: () -> Unit,
    onBack: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showVerifyToRemove by remember { mutableStateOf(false) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var showGuardianReset by remember { mutableStateOf(false) }
    var guardianResetError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "PIN Setup",
            subtitle = "4–6 digit salted PBKDF2 protection",
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(highlightBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Security Status", style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill(
                                label = if (uiState.settings.pinEnabled) "PIN Enabled" else "Not Set",
                                color = if (uiState.settings.pinEnabled) semantics.verified else semantics.warning
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Repeated digits (e.g. 1111) and simple sequences (e.g. 1234) are rejected. Multiple failed attempts trigger a progressive cooldown delay.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    GlassCard {
                        Text(
                            text = if (uiState.settings.pinEnabled) "Update Your PIN" else "Create Your PIN",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { value ->
                                if (value.length <= 6 && value.all { it.isDigit() }) {
                                    newPin = value
                                    errorMsg = null
                                }
                            },
                            label = { Text("New PIN (4–6 digits)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_setup_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { value ->
                                if (value.length <= 6 && value.all { it.isDigit() }) {
                                    confirmPin = value
                                    errorMsg = null
                                }
                            },
                            label = { Text("Confirm PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = errorMsg != null,
                            supportingText = errorMsg?.let { { Text(it) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_confirm_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (newPin != confirmPin) {
                                    errorMsg = "PIN entries do not match."
                                } else {
                                    val result = onSetupPin(newPin)
                                    if (result != null) {
                                        errorMsg = result
                                    } else {
                                        newPin = ""
                                        confirmPin = ""
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_save_button")
                        ) {
                            Text(if (uiState.settings.pinEnabled) "Save New PIN" else "Enable PIN Lock")
                        }
                    }
                }

                if (uiState.settings.pinEnabled) {
                    item {
                        GlassCard {
                            Text("Manage or Reset PIN", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    verifyError = null
                                    showVerifyToRemove = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pin_remove_button")
                            ) {
                                Text("Remove PIN (Requires Current PIN)")
                            }
                            if (uiState.settings.guardianEnabled) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        guardianResetError = null
                                        showGuardianReset = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Reset PIN with Trusted Adult Authorization")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVerifyToRemove) {
        PinPromptDialog(
            title = "Confirm Current PIN",
            description = "Enter your current PIN to disable PIN protection.",
            errorMessage = verifyError,
            onDismiss = { showVerifyToRemove = false },
            onSubmit = { pin ->
                val (ok, err) = onVerifyPin(pin)
                if (ok) {
                    onRemovePin()
                    showVerifyToRemove = false
                } else {
                    verifyError = err
                }
            }
        )
    }

    if (showGuardianReset) {
        PinPromptDialog(
            title = "Trusted Adult PIN Reset",
            description = "Ask ${uiState.settings.guardianName.ifBlank { "your Trusted Adult" }} to enter their guardian PIN to clear the forgotten user PIN.",
            errorMessage = guardianResetError,
            onDismiss = { showGuardianReset = false },
            onSubmit = { pin ->
                if (onVerifyGuardianPin(pin)) {
                    onRemovePin()
                    showGuardianReset = false
                } else {
                    guardianResetError = "Incorrect guardian PIN."
                }
            }
        )
    }
}
