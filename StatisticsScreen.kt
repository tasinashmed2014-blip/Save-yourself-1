package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SaveYourselfTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun StatisticsScreen(
    uiState: MainUiState,
    onOpenProtectionStatus: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val semantics = LocalSemanticColors.current
    val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val last7Days = (6 downTo 0).map { offset ->
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -offset)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        val end = start + 86_400_000L
        val checks = uiState.verificationLogs.count { it.timestamp in start until end }
        val focusMins = uiState.focusSessions.filter { it.completed && it.startTime in start until end }
            .sumOf { it.durationMinutes }
        Triple(dayFmt.format(Date(start)), checks, focusMins)
    }

    val totalVerifiedChecks = uiState.verificationLogs.count { it.status == "VERIFIED_MATCH" }
    val totalFocusMinutes = uiState.focusSessions.filter { it.completed }.sumOf { it.durationMinutes }
    val hasAnyActivity = uiState.verificationLogs.isNotEmpty() || uiState.focusSessions.isNotEmpty()

    val barColor = MaterialTheme.colorScheme.primary
    val focusBarColor = semantics.verified
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(modifier = Modifier.fillMaxSize()) {
        SaveYourselfTopBar(
            title = "Statistics",
            subtitle = "Real local verification & wellbeing logs",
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Zero Fabricated Metrics", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Every number shown below comes directly from your real device checks and completed focus sessions. Blocked DNS query counts are omitted because Android Private DNS does not expose per-domain logs to apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    val blockedVal = if (uiState.vpnState.isRunning || uiState.settings.vpnQueriesToday > 0) {
                        maxOf(uiState.vpnState.blockedToday, uiState.settings.vpnBlockedToday).toString()
                    } else "—"
                    val totalVal = maxOf(uiState.vpnState.queriesToday, uiState.settings.vpnQueriesToday)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatCard("Checks Passed", "$totalVerifiedChecks", "${uiState.verificationLogs.size} total checks", Modifier.weight(1f))
                            SummaryStatCard("Focus Minutes", "$totalFocusMinutes", "${uiState.focusSessions.count { it.completed }} sessions", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatCard(
                                "Blocked DNS Today",
                                blockedVal,
                                if (uiState.vpnState.isRunning) "Live Local DNS VPN" else "Private DNS hides counts",
                                Modifier.weight(1f)
                            )
                            SummaryStatCard(
                                "DNS Queries Today",
                                if (totalVal > 0 || uiState.vpnState.isRunning) "$totalVal" else "—",
                                "DNS-only VPN counter",
                                Modifier.weight(1f)
                            )
                        }
                    }
                }

                item { SectionHeader(title = "Last 7 Days — Verification Checks") }
                item {
                    GlassCard {
                        val maxChecks = (last7Days.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                        BarChartCanvas(
                            labels = last7Days.map { it.first },
                            values = last7Days.map { it.second },
                            maxVal = maxChecks,
                            barColor = barColor,
                            trackColor = trackColor
                        )
                    }
                }

                item { SectionHeader(title = "Last 7 Days — Focus Minutes") }
                item {
                    GlassCard {
                        val maxFocus = (last7Days.maxOfOrNull { it.third } ?: 1).coerceAtLeast(1)
                        BarChartCanvas(
                            labels = last7Days.map { it.first },
                            values = last7Days.map { it.third },
                            maxVal = maxFocus,
                            barColor = focusBarColor,
                            trackColor = trackColor
                        )
                    }
                }

                if (!hasAnyActivity) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.BarChart,
                            title = "Your real report starts here",
                            message = "Run a DNS verification check or complete a Focus session to populate your weekly charts.",
                            actionLabel = "Run DNS Check",
                            onAction = onOpenProtectionStatus
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BarChartCanvas(
    labels: List<String>,
    values: List<Int>,
    maxVal: Int,
    barColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = slotW * 0.48f
            values.forEachIndexed { idx, v ->
                val left = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                if (v > 0) {
                    val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val barH = size.height * ratio
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.forEachIndexed { idx, lbl ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = values[idx].toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
