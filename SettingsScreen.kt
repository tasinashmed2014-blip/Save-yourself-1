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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SupervisedUserCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.NavigationRowItem
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.MainUiState

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onOpenDnsSetup: () -> Unit,
    onOpenCustomBlocklist: () -> Unit,
    onOpenSecurityCenter: () -> Unit,
    onOpenPinSetup: () -> Unit,
    onOpenTrustedAdult: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMotivaSettings: () -> Unit = {},
    onOpenAboutPrivacy: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Settings",
            subtitle = "Theme, protection & privacy preferences",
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
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = {
                                        Text(
                                            when (mode) {
                                                ThemeMode.DARK -> "Dark"
                                                ThemeMode.LIGHT -> "Light"
                                                ThemeMode.SYSTEM -> "System"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Protection") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NavigationRowItem(
                            icon = Icons.Rounded.Dns,
                            title = "DNS Provider & Setup",
                            subtitle = uiState.activeProvider.hostname,
                            onClick = onOpenDnsSetup
                        )
                        NavigationRowItem(
                            icon = Icons.Rounded.Block,
                            title = "Custom Blocklist & Exceptions",
                            subtitle = "${uiState.domainRules.size} rules saved locally",
                            onClick = onOpenCustomBlocklist
                        )
                    }
                }

                item { SectionHeader(title = "Security & Support") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NavigationRowItem(
                            icon = Icons.Rounded.Security,
                            title = "Security Center",
                            subtitle = "Overview of active local safeguards",
                            onClick = onOpenSecurityCenter
                        )
                        NavigationRowItem(
                            icon = Icons.Rounded.Lock,
                            title = "PIN Setup",
                            subtitle = if (uiState.settings.pinEnabled) "Enabled" else "Not configured",
                            onClick = onOpenPinSetup
                        )
                        NavigationRowItem(
                            icon = Icons.Rounded.SupervisedUserCircle,
                            title = "Trusted Adult Setup",
                            subtitle = if (uiState.settings.guardianEnabled) uiState.settings.guardianName else "Optional shared setup",
                            onClick = onOpenTrustedAdult
                        )
                        NavigationRowItem(
                            icon = Icons.Rounded.Notifications,
                            title = "Notifications & Tamper Alerts",
                            subtitle = if (uiState.settings.notifyTamper) "Tamper alerts ON" else "Tamper alerts paused",
                            onClick = onOpenNotifications
                        )
                        NavigationRowItem(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Motiva AI Settings",
                            subtitle = "Language, coaching mode, voice & privacy controls",
                            onClick = onOpenMotivaSettings,
                            modifier = Modifier.testTag("settings_motiva_ai")
                        )
                    }
                }

                item { SectionHeader(title = "Transparency") }
                item {
                    NavigationRowItem(
                        icon = Icons.Rounded.Policy,
                        title = "About & Privacy Policy",
                        subtitle = "Zero tracking, local-first storage & DNS limitations",
                        onClick = onOpenAboutPrivacy,
                        modifier = Modifier.testTag("settings_about_privacy")
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Save Yourself • v1.0 • com.saveyourself.protection",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
