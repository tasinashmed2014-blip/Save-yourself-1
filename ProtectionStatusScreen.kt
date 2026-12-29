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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.dns.ProtectionVerificationStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.verificationStatusLabelAndColor
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState

@Composable
fun ProtectionStatusScreen(
    uiState: MainUiState,
    onRunCheck: () -> Unit,
    onOpenDnsSetup: () -> Unit,
    onBack: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val check = uiState.latestCheck
    val (statusLabel, statusColor) = verificationStatusLabelAndColor(
        check?.status?.name ?: uiState.settings.lastCheckStatus
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Protection Status",
            subtitle = "Verification & connection diagnostics",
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
                            StatusPill(
                                label = statusLabel,
                                color = statusColor,
                                icon = if (check?.status == ProtectionVerificationStatus.VERIFIED_MATCH)
                                    Icons.Rounded.CheckCircle else Icons.Rounded.Warning
                            )
                            Text(
                                text = formatTimestamp(check?.checkedAtMs ?: uiState.settings.lastCheckTimestamp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = check?.headline ?: uiState.settings.lastCheckSummary,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = check?.detail
                                ?: "Tap Run Verification Check to inspect your live Android Private DNS state and test TCP port 853 reachability.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        DiagnosticRow("Target resolver", uiState.activeProvider.hostname)
                        DiagnosticRow("System Private DNS active", check?.systemPrivateDnsActive?.let { if (it) "Yes" else "No" } ?: "Not checked")
                        DiagnosticRow("Detected system host", check?.systemPrivateDnsServerName ?: "None reported")
                        DiagnosticRow("Network transport", check?.transportLabel ?: "Not checked")
                        DiagnosticRow("DoT TLS port 853", check?.let { if (it.resolverReachable) "Reachable (${it.latencyMs ?: 0}ms)" else "Unreachable" } ?: "Not checked")
                        DiagnosticRow("Local DNS VPN", if (uiState.vpnState.isRunning) "Active (${uiState.vpnState.upstreamIp})" else "Off")
                        DiagnosticRow("VPN queries today", "${uiState.vpnState.blockedToday} blocked / ${uiState.vpnState.queriesToday} total")
                        uiState.vpnState.lastBlockedDomain?.let { last ->
                            DiagnosticRow("Last blocked domain", last)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRunCheck,
                                enabled = !uiState.isCheckingDns,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("status_run_check_button")
                            ) {
                                if (uiState.isCheckingDns) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Testing...")
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Run Check")
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenDnsSetup,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Setup Wizard")
                            }
                        }
                    }
                }

                // Troubleshooting Guidance
                item {
                    GlassCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Connection Troubleshooting", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        BulletLine("Wi-Fi says 'No internet' or DNS unreachable: Some public Wi-Fi portals or firewalls block TCP port 853. Switch Private DNS off only while signing in to captive portals, then restore it.")
                        BulletLine("Shows 'Automatic Private DNS Mode': Open Android Network Settings → Private DNS and choose 'Private DNS provider hostname' instead of Automatic.")
                        BulletLine("Shows 'Different Host': Verify there are no typos and no https:// prefix in your system Private DNS hostname.")
                        BulletLine("Blocked counts show '—': Android does not share individual DNS query logs with regular apps when using system Private DNS.")
                    }
                }

                item {
                    SectionHeader(title = "Recent Verification History")
                }

                if (uiState.verificationLogs.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.History,
                            title = "No verification logs yet",
                            message = "Every real check you run is saved locally here so you can verify consistency over time."
                        )
                    }
                } else {
                    items(uiState.verificationLogs.take(20), key = { it.id }) { log ->
                        val (lbl, clr) = verificationStatusLabelAndColor(log.status)
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(log.summary, style = MaterialTheme.typography.titleSmall)
                                StatusPill(label = lbl, color = clr)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${log.providerHostname} • ${log.latencyMs?.let { "${it}ms TLS" } ?: "No handshake"} • ${formatTimestamp(log.timestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun BulletLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("•", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
