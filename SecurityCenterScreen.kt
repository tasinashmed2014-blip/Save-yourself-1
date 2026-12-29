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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupervisedUserCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.NavigationRowItem
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState

@Composable
fun SecurityCenterScreen(
    uiState: MainUiState,
    onOpenPinSetup: () -> Unit,
    onOpenTrustedAdult: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProtectionStatus: () -> Unit,
    onBack: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val score = listOf(
        uiState.settings.lastCheckStatus == "VERIFIED_MATCH",
        uiState.settings.pinEnabled,
        uiState.settings.guardianEnabled,
        uiState.settings.notifyTamper
    ).count { it }

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Security Center",
            subtitle = "Transparent protection controls",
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
                    GlassCard(highlightBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Safeguards Active", style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill(
                                label = "$score / 4 configured",
                                color = if (score >= 3) semantics.verified else semantics.warning
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "All PINs are stored as salted PBKDF2WithHmacSHA256 hashes wrapped with Android Keystore AES/GCM when available. Never stored in plaintext.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    NavigationRowItem(
                        icon = Icons.Rounded.Lock,
                        title = "App PIN Protection",
                        subtitle = if (uiState.settings.pinEnabled)
                            "Active with failed-attempt delay protection"
                        else "Create a 4–6 digit PIN to lock sensitive settings",
                        badgeText = if (uiState.settings.pinEnabled) "Active" else "Off",
                        badgeColor = if (uiState.settings.pinEnabled) semantics.verified else semantics.warning,
                        onClick = onOpenPinSetup,
                        modifier = Modifier.testTag("security_open_pin")
                    )
                }

                item {
                    NavigationRowItem(
                        icon = Icons.Rounded.SupervisedUserCircle,
                        title = "Trusted Adult Setup",
                        subtitle = if (uiState.settings.guardianEnabled)
                            "Connected: ${uiState.settings.guardianName} (transparent setup)"
                        else "Optional mutual setup for shared accountability",
                        badgeText = if (uiState.settings.guardianEnabled) "Linked" else "Optional",
                        badgeColor = if (uiState.settings.guardianEnabled) semantics.verified else MaterialTheme.colorScheme.secondary,
                        onClick = onOpenTrustedAdult,
                        modifier = Modifier.testTag("security_open_guardian")
                    )
                }

                item {
                    NavigationRowItem(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Tamper & Check Alerts",
                        subtitle = if (uiState.settings.notifyTamper)
                            "Enabled — alerts when checks or restarts detect unverified DNS"
                        else "Paused — open to review notification settings",
                        badgeText = if (uiState.settings.notifyTamper) "On" else "Paused",
                        badgeColor = if (uiState.settings.notifyTamper) semantics.verified else semantics.warning,
                        onClick = onOpenNotifications
                    )
                }

                item {
                    NavigationRowItem(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "System DNS Integrity Check",
                        subtitle = "Verify Android LinkProperties Private DNS & port 853 reachability",
                        onClick = onOpenProtectionStatus
                    )
                }

                item {
                    GlassCard {
                        Text("User Safety Commitment", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Save Yourself never blocks access to Android System Settings, uninstall controls, or emergency phone functions. No covert monitoring or secret data collection exists anywhere in this app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
