package com.example.ui.screens.streak

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.streak.CalendarDayCell
import com.example.streak.StreakDateCalculator
import com.example.streak.StreakMilestone
import com.example.streak.StreakMilestones
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors

@Composable
fun PurpleFlameIcon(
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.42f),
                        secondary.copy(alpha = 0.14f)
                    )
                )
            )
            .border(1.dp, secondary.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = "Purple streak flame icon",
            tint = secondary,
            modifier = Modifier.size((sizeDp * 0.58f).dp)
        )
    }
}

@Composable
fun AnimatedStreakHeroRing(
    currentDays: Int,
    goalDays: Int,
    goalProgress: Float,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = goalProgress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "streak_ring_progress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeStart = MaterialTheme.colorScheme.primary
    val activeEnd = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(216.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            val sweep = (if (animatedProgress > 0f) animatedProgress else 0.02f) * 360f
            drawArc(
                brush = Brush.sweepGradient(listOf(activeStart, activeEnd, activeStart)),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PurpleFlameIcon(sizeDp = 38)
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedContent(
                targetState = currentDays,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 2 }) togetherWith
                        (fadeOut() + slideOutVertically { -it / 2 })
                },
                label = "streak_day_count"
            ) { count ->
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = if (currentDays == 1) "day of $goalDays" else "days of $goalDays",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeeklyCalendarCard(
    weekDays: List<Long>,
    todayEpochDay: Long,
    checkedInDays: Set<Long>,
    activeResetEpochDay: Long,
    configured: Boolean,
    onToggleToday: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val semantics = LocalSemanticColors.current

    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("This Week", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${weekDays.count { it in checkedInDays }} / 7 checked in",
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondary
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { day ->
                val ymd = StreakDateCalculator.toYmd(day)
                val isToday = day == todayEpochDay
                val checked = day in checkedInDays
                val inStreak = configured && activeResetEpochDay >= 0L && day in activeResetEpochDay..todayEpochDay

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(if (isToday) Modifier.clickable(onClick = onToggleToday) else Modifier)
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = StreakDateCalculator.shortWeekdayLabel(day),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) colors.secondary else colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    checked -> colors.primary
                                    inStreak -> colors.primaryContainer
                                    else -> colors.surfaceContainerHighest
                                }
                            )
                            .border(
                                width = if (isToday) 2.dp else 1.dp,
                                color = when {
                                    isToday -> colors.secondary
                                    checked -> colors.secondary.copy(alpha = 0.5f)
                                    inStreak -> colors.primary.copy(alpha = 0.35f)
                                    else -> colors.outlineVariant
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (checked) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Completed day ${ymd.day}",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = ymd.day.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (inStreak) colors.onPrimaryContainer else colors.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    checked -> semantics.verified
                                    inStreak -> colors.secondary.copy(alpha = 0.6f)
                                    else -> colors.outlineVariant.copy(alpha = 0.4f)
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyCalendarCard(
    year: Int,
    month: Int,
    cells: List<CalendarDayCell>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val semantics = LocalSemanticColors.current
    val weekdayHeaders = listOf("S", "M", "T", "W", "T", "F", "S")

    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
                text = StreakDateCalculator.formatMonthYear(year, month),
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayHeaders.forEach { h ->
                Text(
                    text = h,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                week.forEach { cell ->
                    val alpha = if (cell.isInCurrentMonth) 1f else 0.3f
                    val bgColor = when {
                        cell.isCheckedIn -> colors.primary.copy(alpha = 0.9f * alpha)
                        cell.isInActiveStreak -> colors.primaryContainer.copy(alpha = 0.85f * alpha)
                        else -> colors.surfaceContainerHighest.copy(alpha = 0.35f * alpha)
                    }
                    val borderColor = when {
                        cell.isToday -> colors.secondary
                        cell.isResetDay -> semantics.warning.copy(alpha = 0.8f * alpha)
                        else -> androidx.compose.ui.graphics.Color.Transparent
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(if (cell.isToday || cell.isResetDay) 1.5.dp else 0.dp, borderColor, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = cell.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (cell.isToday || cell.isCheckedIn) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    cell.isCheckedIn -> colors.onPrimary.copy(alpha = alpha)
                                    cell.isInActiveStreak -> colors.onPrimaryContainer.copy(alpha = alpha)
                                    cell.isFuture -> colors.onSurfaceVariant.copy(alpha = 0.45f * alpha)
                                    else -> colors.onSurface.copy(alpha = alpha)
                                }
                            )
                            if (cell.isResetDay) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(semantics.warning)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendItem(color = colors.primary, label = "Checked in")
            LegendItem(color = colors.primaryContainer, label = "Active span")
            LegendItem(color = semantics.warning, label = "Start / Reset")
        }
    }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun MilestonesSection(currentDays: Int) {
    val semantics = LocalSemanticColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StreakMilestones.all.forEach { milestone ->
            MilestoneRow(
                milestone = milestone,
                unlocked = currentDays >= milestone.days,
                accent = semantics.verified
            )
        }
    }
}

@Composable
private fun MilestoneRow(
    milestone: StreakMilestone,
    unlocked: Boolean,
    accent: androidx.compose.ui.graphics.Color
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (unlocked) colors.primaryContainer.copy(alpha = 0.48f) else colors.surfaceContainer,
        border = BorderStroke(1.dp, if (unlocked) accent.copy(alpha = 0.45f) else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) accent.copy(alpha = 0.18f) else colors.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = if (unlocked) accent else colors.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${milestone.days}d • ${milestone.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Text(
                    text = milestone.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            StatusPill(
                label = if (unlocked) "Earned" else "${milestone.days}d",
                color = if (unlocked) accent else colors.onSurfaceVariant
            )
        }
    }
}
