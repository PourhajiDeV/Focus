package com.focus.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.focus.app.ui.theme.ParallaxSectionHeader
import com.focus.app.ui.theme.glassFillColor
import com.focus.app.ui.theme.glassSpecularBorder
import com.focus.app.ui.theme.realGlassBlur
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focus.app.data.DailyFocusPoint
import com.focus.app.data.FocusSession
import com.focus.app.data.SessionStatus
import com.focus.app.data.TopicFocusStat
import com.focus.app.ui.FocusViewModel
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.ShareCardGenerator
import com.focus.app.util.TimeFormatters

private enum class HistoryFilter {
    ALL, COMPLETED, CANCELLED
}

@Composable
fun HistoryScreen(viewModel: FocusViewModel) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val sessions by viewModel.sessions.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val weeklyPoints by viewModel.weeklyPoints.collectAsState()
    val topicBreakdown by viewModel.topicBreakdown.collectAsState()
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }

    val filtered = remember(sessions, filter) {
        when (filter) {
            HistoryFilter.ALL -> sessions
            HistoryFilter.COMPLETED -> sessions.filter { it.status == SessionStatus.COMPLETED }
            HistoryFilter.CANCELLED -> sessions.filter { it.status == SessionStatus.CANCELLED }
        }
    }

    val listState = rememberLazyListState()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 114.dp)
        ) {
            item {
                ParallaxSectionHeader(
                    title = strings.focusHistoryTitle,
                    subtitle = strings.savedLocallySubtitle,
                    scrollOffsetProvider = {
                        if (listState.firstVisibleItemIndex > 0) 240f
                        else listState.firstVisibleItemScrollOffset.toFloat()
                    },
                    trailing = {
                        Button(
                            onClick = {
                                ShareCardGenerator.shareSummary(context, stats, strings.isPersian)
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.share,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.share,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                )
            }

            // KPI Stats Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Today,
                        value = TimeFormatters.formatMinutesSummary(
                            stats.todayMinutes,
                            strings.isPersian
                        ),
                        label = strings.statToday
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.CheckCircle,
                        value = "${stats.completedCount}",
                        label = strings.statCompleted
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.LocalFireDepartment,
                        value = if (strings.isPersian) {
                            "${stats.currentStreakDays} روز"
                        } else {
                            "${stats.currentStreakDays}d"
                        },
                        label = strings.statStreak
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        value = "${stats.completionRatePercent}%",
                        label = strings.statRate
                    )
                }
            }

            // Last 7 Days Bar Chart Card
            item {
                WeeklyChartCard(
                    weeklyPoints = weeklyPoints,
                    weeklyTotalMinutes = stats.weeklyMinutesTotal,
                    onShareWeekly = {
                        ShareCardGenerator.shareWeeklySummary(
                            context = context,
                            stats = stats,
                            weeklyPoints = weeklyPoints,
                            isPersian = strings.isPersian
                        )
                    }
                )
            }

            // Topic Breakdown Card
            if (topicBreakdown.isNotEmpty()) {
                item {
                    TopicBreakdownCard(topics = topicBreakdown)
                }
            }

            // Filter row
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = filter == HistoryFilter.ALL,
                            onClick = { filter = HistoryFilter.ALL },
                            label = {
                                Text(
                                    text = "${strings.filterAll} (${sessions.size})",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = filter == HistoryFilter.COMPLETED,
                            onClick = { filter = HistoryFilter.COMPLETED },
                            label = {
                                Text(
                                    text = "${strings.filterCompleted} (${stats.completedCount})",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = filter == HistoryFilter.CANCELLED,
                            onClick = { filter = HistoryFilter.CANCELLED },
                            label = {
                                Text(
                                    text = "${strings.filterCancelled} (${stats.cancelledCount})",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.noSessionsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.noSessionsSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        onShare = {
                            ShareCardGenerator.shareSession(
                                context,
                                session,
                                stats,
                                strings.isPersian
                            )
                        },
                        onDelete = { viewModel.deleteSession(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyChartCard(
    weeklyPoints: List<DailyFocusPoint>,
    weeklyTotalMinutes: Long,
    onShareWeekly: () -> Unit
) {
    val strings = LocalStrings.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val maxMinutes = (weeklyPoints.maxOfOrNull { it.minutes } ?: 0L).coerceAtLeast(30L)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .realGlassBlur(shape = RoundedCornerShape(26.dp), blurRadius = 26.dp),
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = glassSpecularBorder(accent = primary, emphasis = 1.15f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = strings.weeklyChartTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = TimeFormatters.formatMinutesSummary(
                                weeklyTotalMinutes,
                                strings.isPersian
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = primary
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onShareWeekly,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.shareWeekly,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 7-day bar chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val points = if (weeklyPoints.size == 7) weeklyPoints else return@Canvas
                val slotWidth = size.width / 7f
                val barWidth = (slotWidth * 0.42f).coerceAtMost(24.dp.toPx())
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                points.forEachIndexed { idx, point ->
                    val cx = slotWidth * (idx + 0.5f)
                    val ratio = (point.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                    val barH = (size.height * ratio).coerceAtLeast(6.dp.toPx())
                    val color = when {
                        point.isToday -> primary
                        point.minutes > 0L -> secondary.copy(alpha = 0.78f)
                        else -> emptyBarColor
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx - barWidth / 2f, size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = corner
                    )
                }
            }

            // Day labels + minute badges
            Row(modifier = Modifier.fillMaxWidth()) {
                weeklyPoints.forEach { point ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = point.dayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (point.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (point.isToday) {
                                primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                        if (point.minutes > 0L) {
                            Text(
                                text = "${point.minutes}${strings.minuteShort}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicBreakdownCard(topics: List<TopicFocusStat>) {
    val strings = LocalStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .realGlassBlur(shape = RoundedCornerShape(24.dp), blurRadius = 24.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = glassSpecularBorder(emphasis = 1.05f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.topicBreakdownTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            topics.forEach { topic ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = topic.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${TimeFormatters.formatMinutesSummary(topic.minutes, strings.isPersian)} (${topic.percent}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (topic.percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String
) {
    Surface(
        modifier = modifier.realGlassBlur(shape = RoundedCornerShape(22.dp), blurRadius = 22.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = glassSpecularBorder(accent = MaterialTheme.colorScheme.primary, emphasis = 1.05f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: FocusSession,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val isCompleted = session.status == SessionStatus.COMPLETED
    val statusColor = if (isCompleted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .realGlassBlur(shape = RoundedCornerShape(22.dp), blurRadius = 22.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = glassSpecularBorder(accent = statusColor, emphasis = 1.0f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                    contentDescription = session.status.name,
                    tint = statusColor,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = session.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (isCompleted) strings.statusCompleted else strings.statusCancelled,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = "${TimeFormatters.formatActualDuration(session.actualDurationSeconds, strings.isPersian)} / ${session.plannedDurationMinutes} ${strings.minutesUnit}  |  ${TimeFormatters.formatDateTime(session.startedAtMillis, strings.isPersian)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!isCompleted && session.cancelReason.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${strings.notePrefix} ${session.cancelReason}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = strings.share,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
