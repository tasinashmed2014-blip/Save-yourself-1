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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.data.local.DomainRuleEntity
import com.example.data.local.RuleType
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.PinPromptDialog
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState

@Composable
fun CustomBlocklistScreen(
    uiState: MainUiState,
    onAddRule: (String, RuleType, String) -> String?,
    onApproveRule: (DomainRuleEntity, String) -> Boolean,
    onDeleteRule: (DomainRuleEntity) -> Unit,
    onBack: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    var selectedTab by remember { mutableStateOf(RuleType.BLOCK) }
    var domainInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    var pendingApproveRule by remember { mutableStateOf<DomainRuleEntity?>(null) }
    var approvePinError by remember { mutableStateOf<String?>(null) }

    val filteredRules = uiState.domainRules.filter { it.type == selectedTab.name }

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Custom Blocklist",
            subtitle = "Local rules & guardian-approved exceptions",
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
                        Text(
                            text = "Note: Android Private DNS uses your selected resolver's server-side filtering. Rules saved here are stored privately on-device for your personal commitment list and future local VPN DNS mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = selectedTab == RuleType.BLOCK,
                            onClick = { selectedTab = RuleType.BLOCK },
                            label = {
                                Text("Blocked (${uiState.domainRules.count { it.type == RuleType.BLOCK.name }})")
                            },
                            modifier = Modifier.testTag("blocklist_tab_block")
                        )
                        FilterChip(
                            selected = selectedTab == RuleType.ALLOW,
                            onClick = { selectedTab = RuleType.ALLOW },
                            label = {
                                Text("Exceptions (${uiState.domainRules.count { it.type == RuleType.ALLOW.name }})")
                            },
                            modifier = Modifier.testTag("blocklist_tab_allow")
                        )
                    }
                }

                item {
                    GlassCard {
                        Text(
                            text = if (selectedTab == RuleType.BLOCK) "Add Domain to Block" else "Request Allowed Exception",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = domainInput,
                            onValueChange = {
                                domainInput = it
                                inputError = null
                            },
                            label = { Text("Domain name") },
                            placeholder = { Text("example.com") },
                            singleLine = true,
                            isError = inputError != null,
                            supportingText = inputError?.let { { Text(it) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("blocklist_domain_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("Optional reason / note") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (selectedTab == RuleType.ALLOW && uiState.settings.guardianEnabled && uiState.settings.guardianApproveBlocklist) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "New exceptions require approval from ${uiState.settings.guardianName.ifBlank { "your Trusted Adult" }}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.warning
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val err = onAddRule(domainInput, selectedTab, noteInput)
                                if (err != null) {
                                    inputError = err
                                } else {
                                    domainInput = ""
                                    noteInput = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("blocklist_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (selectedTab == RuleType.BLOCK) "Add Blocked Domain" else "Submit Exception")
                        }
                    }
                }

                if (filteredRules.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = if (selectedTab == RuleType.BLOCK) Icons.Rounded.Block else Icons.Rounded.VerifiedUser,
                            title = if (selectedTab == RuleType.BLOCK) "No custom blocked domains" else "No exception domains",
                            message = "Add safe domain names above to manage your personal list locally."
                        )
                    }
                } else {
                    items(filteredRules, key = { it.id }) { rule ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = rule.domain,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        if (!rule.isApproved) {
                                            StatusPill(label = "Pending", color = semantics.warning)
                                        } else {
                                            StatusPill(
                                                label = if (selectedTab == RuleType.BLOCK) "Blocked" else "Allowed",
                                                color = if (selectedTab == RuleType.BLOCK) semantics.alert else semantics.verified
                                            )
                                        }
                                    }
                                    if (rule.note.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = rule.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteRule(rule) },
                                    modifier = Modifier.testTag("delete_rule_${rule.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove ${rule.domain}"
                                    )
                                }
                            }
                            if (!rule.isApproved) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        approvePinError = null
                                        pendingApproveRule = rule
                                    }
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Approve with Guardian PIN")
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    pendingApproveRule?.let { rule ->
        PinPromptDialog(
            title = "Guardian Approval",
            description = "Enter Trusted Adult PIN to approve exception for ${rule.domain}.",
            errorMessage = approvePinError,
            onDismiss = { pendingApproveRule = null },
            onSubmit = { pin ->
                if (onApproveRule(rule, pin)) {
                    pendingApproveRule = null
                    approvePinError = null
                } else {
                    approvePinError = "Incorrect guardian PIN."
                }
            }
        )
    }
}
