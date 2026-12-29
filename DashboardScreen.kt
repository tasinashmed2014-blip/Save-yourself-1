package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupervisedUserCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.NavigationRowItem
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShieldLogoMark
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.verificationStatusLabelAndColor
import com.example.motiva.MotivaCoachingMode
import com.example.motiva.MotivaLanguagePref
import com.example.motiva.MotivaPromptBuilder
import com.example.streak.StreakDateCalculator
import com.example.ui.screens.motiva.MotivaAvatarOrb
import com.example.ui.screens.streak.PurpleFlameIcon
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.PersonalStreakUiState

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    streakState: PersonalStreakUiState,
    onRunCheck: () -> Unit,
    onOpenDnsSetup: () -> Unit,
    onOpenProtectionStatus: () -> Unit,
    onOpenCustomBlocklist: () -> Unit,
    onOpenSecurityCenter: () -> Unit,
    onOpenTrustedAdult: () -> Unit,
    onOpenPersonalStreak: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMotivaChat: () -> Unit = {}
) {
    val semantics = LocalSemanticColors.current
    val (statusLabel, statusColor) = verificationStatusLabelAndColor(uiState.settings.lastCheckStatus)
    val goalMinutes = uiState.settings.dailyFocusGoalMinutes.coerceAtLeast(1)
    val focusProgress = (uiState.todayFocusMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShieldLogoMark(sizeDp = 42)
                        Column {
                            Text(
                                text = "Save Yourself",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Digital Protection Dashboard",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("dashboard_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (uiState.unreadEventsCount > 0) {
                                    Badge {
                                        Text(uiState.unreadEventsCount.coerceAtMost(9).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Open notifications"
                            )
                        }
                    }
                }
            }

            // Hero Protection Status Card
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_shield_hero_1798492234718)
                } else null

                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_hero_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_shield_hero_1798492234718,
                            contentDescription = "Abstract deep purple protective shield art",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            alpha = if (semantics.isDark) 0.36f else 0.14f,
                            modifier = Modifier
                                .matchParentSize()
                                .clip(MaterialTheme.shapes.large)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.62f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = statusLabel, color = statusColor)
                                StatusPill(
                                    label = if (uiState.settings.protectionIntentEnabled) "Monitoring ON" else "Setup Needed",
                                    color = if (uiState.settings.protectionIntentEnabled) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (uiState.settings.lastCheckStatus == "VERIFIED_MATCH") {
                                        "Private DNS Verified"
                                    } else {
                                        "Verify DNS Protection"
                                    },
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.activeProvider.hostname.ifBlank { "No DNS hostname configured" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Last check: ${formatTimestamp(uiState.settings.lastCheckTimestamp)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onRunCheck,
                                    enabled = !uiState.isCheckingDns,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dashboard_verify_button")
                                ) {
                                    if (uiState.isCheckingDns) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Checking...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Check Now")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenDnsSetup,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dashboard_dns_setup_button")
                                ) {
                                    Text("Setup Guide")
                                }
                            }
                        }
                    }
                }
            }

            // Honest Telemetry Row (Zero Fabricated Metrics)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val todayEpoch = StreakDateCalculator.todayEpochDay()
                    val persistedBlocked = if (uiState.settings.vpnCounterEpochDay == todayEpoch) uiState.settings.vpnBlockedToday else 0
                    val vpnMeasured = uiState.vpnState.isRunning || persistedBlocked > 0 || uiState.settings.vpnCounterEpochDay == todayEpoch
                    val blockedDisplay = if (vpnMeasured) {
                        maxOf(uiState.vpnState.blockedToday, persistedBlocked).toString()
                    } else "—"
                    val blockedCaption = when {
                        uiState.vpnState.isRunning -> "Live via Local DNS VPN"
                        vpnMeasured -> "From today's VPN session"
                        else -> "Not exposed by Private DNS"
                    }
                    MetricTile(
                        title = "Blocked DNS Today",
                        value = blockedDisplay,
                        caption = blockedCaption,
                        icon = Icons.Rounded.Shield,
                        accent = if (uiState.vpnState.isRunning) semantics.verified else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenProtectionStatus)
                    )
                    MetricTile(
                        title = "Checks Recorded",
                        value = uiState.verificationLogs.size.toString(),
                        caption = "Real device verifications",
                        icon = Icons.Rounded.VerifiedUser,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenStatistics)
                    )
                }
            }

            // Security & Trusted Adult Status Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricTile(
                        title = "Security PIN",
                        value = if (uiState.settings.pinEnabled) "Active" else "Off",
                        caption = if (uiState.settings.pinEnabled) "PBKDF2 salted hash" else "Tap to protect settings",
                        icon = Icons.Rounded.Lock,
                        accent = if (uiState.settings.pinEnabled) semantics.verified else semantics.warning,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenSecurityCenter)
                    )
                    MetricTile(
                        title = "Trusted Adult",
                        value = if (uiState.settings.guardianEnabled) "Linked" else "Optional",
                        caption = if (uiState.settings.guardianEnabled) uiState.settings.guardianName else "Tap to configure",
                        icon = Icons.Rounded.SupervisedUserCircle,
                        accent = if (uiState.settings.guardianEnabled) semantics.verified else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenTrustedAdult)
                    )
                }
            }

            // Personal Streak Private Card (Strictly Local, Never Shared With Guardians)
            item {
                GlassCard(
                    onClick = onOpenPersonalStreak,
                    highlightBorder = true,
                    modifier = Modifier.testTag("dashboard_personal_streak_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            PurpleFlameIcon(sizeDp = 44)
                            Column {
                                Text(
                                    text = "Personal Streak",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (streakState.configured) {
                                        "Private • ${streakState.goalDays}-day personal goal"
                                    } else {
                                        "Private • Tap to begin voluntarily"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${streakState.currentStreakDays}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = if (streakState.currentStreakDays == 1) "day" else "days",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { streakState.goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (streakState.configured) "${streakState.goalPercent}% toward goal" else "Local-only • Zero judgment",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Open tracker →",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Focus Mode Progress Card
            item {
                GlassCard(
                    onClick = onOpenFocusMode,
                    modifier = Modifier.testTag("dashboard_focus_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Focus & Wellbeing",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "${uiState.todayFocusMinutes} / ${uiState.settings.dailyFocusGoalMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { focusProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.settings.motivationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick Actions & Modules
            item {
                SectionHeader(title = "Protection Tools", actionLabel = "Settings", onActionClick = onOpenSettings)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NavigationRowItem(
                        icon = Icons.Rounded.Dns,
                        title = "Protection Status & Diagnostics",
                        subtitle = "Connectivity, LinkProperties check, and troubleshooting",
                        badgeText = statusLabel,
                        badgeColor = statusColor,
                        onClick = onOpenProtectionStatus,
                        modifier = Modifier.testTag("quick_protection_status")
                    )
                    NavigationRowItem(
                        icon = Icons.Rounded.Block,
                        title = "Custom Blocklist & Exceptions",
                        subtitle = "${uiState.domainRules.size} local domain rule${if (uiState.domainRules.size == 1) "" else "s"} configured",
                        onClick = onOpenCustomBlocklist,
                        modifier = Modifier.testTag("quick_blocklist")
                    )
                    NavigationRowItem(
                        icon = Icons.Rounded.Security,
                        title = "Security Center",
                        subtitle = "PIN lock, Trusted Adult approval, and tamper alerts",
                        onClick = onOpenSecurityCenter,
                        modifier = Modifier.testTag("quick_security_center")
                    )
                }
            }

            // Contextual Motiva AI Coach Card (local offline prompt — zero streak data transmitted)
            if (uiState.settings.motivaContextualEnabled) {
                item {
                    val mode = MotivaCoachingMode.fromId(uiState.settings.motivaCoachingMode)
                    val greeting = MotivaPromptBuilder.contextualGreeting(
                        mode,
                        MotivaLanguagePref.fromId(uiState.settings.motivaLanguage)
                    )
                    GlassCard(
                        onClick = onOpenMotivaChat,
                        highlightBorder = true,
                        modifier = Modifier.testTag("dashboard_motiva_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MotivaAvatarOrb(size = 44.dp, isActive = false)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Motiva AI • ${mode.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(78.dp))
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    caption: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.secondary
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
