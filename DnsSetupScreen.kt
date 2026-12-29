package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dns.DnsProviders
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState
import com.example.vpn.DnsFilterVpnService
import com.example.vpn.DnsPacketParser

@Composable
fun DnsSetupScreen(
    uiState: MainUiState,
    onSelectProvider: (String, String) -> String?,
    onToggleMonitoring: (Boolean) -> Unit,
    onVerifyNow: () -> Unit,
    onOpenProtectionStatus: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val semantics = LocalSemanticColors.current
    var customInput by remember(uiState.settings.customDnsHostname) {
        mutableStateOf(uiState.settings.customDnsHostname)
    }
    var customError by remember { mutableStateOf<String?>(null) }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            DnsFilterVpnService.start(context)
            onShowMessage("Local DNS VPN started")
        } else {
            onShowMessage("VPN permission was declined")
        }
    }

    fun startOrStopVpn() {
        if (uiState.vpnState.isRunning) {
            DnsFilterVpnService.stop(context)
            onShowMessage("Local DNS VPN stopped")
        } else {
            val prepareIntent = VpnService.prepare(context)
            if (prepareIntent != null) {
                vpnPermissionLauncher.launch(prepareIntent)
            } else {
                DnsFilterVpnService.start(context)
                onShowMessage("Local DNS VPN started")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "DNS Protection Setup",
            subtitle = "Guided Android Private DNS wizard",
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text("What DNS filtering does", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Private DNS sends encrypted DNS-over-TLS lookups to a family-safe resolver that refuses known adult, phishing, or malware domains. Save Yourself never silently alters system settings—you stay in full control.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.dns_limitations_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.warning
                        )
                    }
                }

                item { SectionHeader(title = "Option A — Local DNS VPN Filter (Custom Blocklist + Live Count)") }

                item {
                    val upstreamIp = DnsPacketParser.upstreamIpForProvider(uiState.activeProvider.id)
                    GlassCard(highlightBorder = uiState.vpnState.isRunning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Local DNS Shield (VpnService)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            StatusPill(
                                label = if (uiState.vpnState.isRunning) "Active" else "Off",
                                color = if (uiState.vpnState.isRunning) semantics.verified
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Routes only DNS queries via 10.89.0.1/32 to enforce your local blocklist and measure real blocked DNS counts. Regular app traffic is never routed through the VPN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Upstream resolver: ${uiState.activeProvider.name} ($upstreamIp) • Today: ${uiState.vpnState.blockedToday} blocked / ${uiState.vpnState.queriesToday} queries",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        uiState.vpnState.lastError?.let { err ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(err, style = MaterialTheme.typography.bodySmall, color = semantics.alert)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = ::startOrStopVpn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dns_vpn_toggle_button")
                        ) {
                            Text(if (uiState.vpnState.isRunning) "Stop Local DNS VPN" else "Enable Local DNS VPN")
                        }
                    }
                }

                item { SectionHeader(title = "Option B — Choose a DNS Provider (Private DNS)") }

                items(DnsProviders.allBuiltIn) { provider ->
                    val selected = uiState.settings.selectedProviderId == provider.id
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectProvider(provider.id, "") }
                            .testTag("dns_provider_${provider.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.RadioButtonChecked
                                else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = provider.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (provider.recommended) {
                                        StatusPill(label = "Default", color = semantics.verified)
                                    }
                                }
                                Text(
                                    text = provider.hostname,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = provider.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (provider.blocksAdultContent) {
                                        StatusPill(label = "Adult filter", color = MaterialTheme.colorScheme.secondary)
                                    }
                                    if (provider.blocksMalwarePhishing) {
                                        StatusPill(label = "Malware/Phishing", color = semantics.info)
                                    }
                                }
                            }
                        }
                    }
                }

                // Custom DNS Provider Card
                item {
                    val isCustom = uiState.settings.selectedProviderId == "custom"
                    GlassCard(highlightBorder = isCustom) {
                        Text(
                            text = "Optional Custom DoT Resolver",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = customInput,
                            onValueChange = {
                                customInput = it
                                customError = null
                            },
                            label = { Text("DNS-over-TLS hostname") },
                            placeholder = { Text("family.example-dns.com") },
                            singleLine = true,
                            isError = customError != null,
                            supportingText = customError?.let { { Text(it) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_dns_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { customError = onSelectProvider("custom", customInput) },
                            modifier = Modifier.testTag("save_custom_dns_button")
                        ) {
                            Text("Use Custom Hostname")
                        }
                    }
                }

                item { SectionHeader(title = "2. Configure Android Private DNS") }

                item {
                    val targetHost = uiState.activeProvider.hostname
                    GlassCard {
                        Text(
                            text = "Step-by-step setup:",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        WizardStep("1", "Copy the resolver hostname below.")
                        WizardStep("2", "Open Android Network Settings → Private DNS.")
                        WizardStep("3", "Select 'Private DNS provider hostname', paste it, and tap Save.")
                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = targetHost.ifBlank { "family.cloudflare-dns.com" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(targetHost))
                                        onShowMessage("Copied $targetHost")
                                    },
                                    modifier = Modifier.testTag("copy_dns_hostname_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy hostname"
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
                                runCatching { context.startActivity(intent) }.onFailure {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_system_dns_settings_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Network Settings")
                        }
                    }
                }

                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Verification Reminders", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Notify me if Private DNS appears inactive during checks or after restart.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.settings.protectionIntentEnabled,
                                onCheckedChange = onToggleMonitoring,
                                modifier = Modifier.testTag("monitoring_intent_switch")
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onVerifyNow()
                                onOpenProtectionStatus()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("verify_setup_button")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify Now")
                        }
                        OutlinedButton(
                            onClick = onOpenProtectionStatus,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Troubleshoot")
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun WizardStep(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "$number.",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
