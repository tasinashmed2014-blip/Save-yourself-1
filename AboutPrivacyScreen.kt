package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.ShieldLogoMark

@Composable
fun AboutPrivacyScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "About & Privacy Policy",
            subtitle = "Local-first & transparent by design",
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(highlightBorder = true) {
                        ShieldLogoMark(sizeDp = 48)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Save Yourself", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Version 1.0 • Package com.saveyourself.protection",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.privacy_commitment),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    PolicySection(
                        title = "What We Never Collect",
                        body = "• No browsing history or visited URLs.\n• No third-party advertising SDKs or behavioral analytics.\n• No mandatory cloud account or remote tracking.\n• No covert surveillance or hidden remote control."
                    )
                }

                item {
                    PolicySection(
                        title = "Where Your Data Lives",
                        body = "Settings, salted PBKDF2 PIN hashes (wrapped with Android Keystore AES/GCM when available), custom domain rules, verification check logs, and focus session records are stored strictly locally using Jetpack DataStore and Room SQLite on your device."
                    )
                }

                item {
                    PolicySection(
                        title = "Honest DNS Filtering Limitations",
                        body = stringResource(R.string.dns_limitations_notice) +
                            "\n\nAdditionally, Android does not allow apps to silently modify system Private DNS settings, nor does it expose individual blocked query counts to third-party apps."
                    )
                }

                item {
                    PolicySection(
                        title = "User Autonomy & Safety",
                        body = "Save Yourself never blocks access to Android System Settings, app uninstall controls, or emergency device features. Trusted Adult support requires explicit shared setup on the device."
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    GlassCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
