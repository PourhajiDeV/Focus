package com.focus.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.focus.app.data.SessionStatus
import com.focus.app.ui.FocusViewModel
import com.focus.app.ui.components.AnimatedHeartBadge
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.ShareCardGenerator
import com.focus.app.util.TimeFormatters
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class LabelPreset(
    val title: String,
    val icon: ImageVector
)

private data class DurationPreset(
    val minutes: Int,
    val enLabel: String,
    val faLabel: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    viewModel: FocusViewModel,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val prefs by viewModel.preferences.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val permissionStatus by viewModel.permissionStatus.collectAsState()
    val lastCompleted by viewModel.lastCompletedSession.collectAsState()

    var selectedMinutes by rememberSaveable { mutableIntStateOf(prefs.defaultDurationMinutes) }
    var selectedLabel by rememberSaveable { mutableStateOf(prefs.defaultLabel) }
    var customLabel by rememberSaveable { mutableStateOf("") }
    var isCustomLabel by rememberSaveable { mutableStateOf(false) }

    var soundEnabled by rememberSaveable { mutableStateOf(prefs.defaultSoundEnabled) }
    var vibrateEnabled by rememberSaveable { mutableStateOf(prefs.defaultVibrateEnabled) }
    var dndEnabled by rememberSaveable { mutableStateOf(prefs.defaultDndEnabled) }
    var isCycleMode by rememberSaveable { mutableStateOf(false) }
    var cycleRounds by rememberSaveable { mutableIntStateOf(4) }
    var breakMinutes by rememberSaveable { mutableIntStateOf(5) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val durationPresets = remember {
        listOf(
            DurationPreset(15, "15m", "15د"),
            DurationPreset(25, "25m", "25د"),
            DurationPreset(50, "50m", "50د"),
            DurationPreset(60, "1h", "1س"),
            DurationPreset(90, "1:30h", "1:30س"),
            DurationPreset(120, "2h", "2س"),
            DurationPreset(180, "3h", "3س")
        )
    }

    val labelPresets = listOf(
        LabelPreset(strings.presetDeepFocus, Icons.Rounded.SelfImprovement),
        LabelPreset(strings.presetStudy, Icons.Rounded.School),
        LabelPreset(strings.presetReading, Icons.AutoMirrored.Rounded.MenuBook),
        LabelPreset(strings.presetWork, Icons.Rounded.Work)
    )

    LaunchedEffect(strings.isPersian) {
        if (!isCustomLabel && labelPresets.none { it.title == selectedLabel }) {
            selectedLabel = strings.presetDeepFocus
        }
    }

    val totalLockDurationMinutes = if (isCycleMode) {
        (selectedMinutes * cycleRounds) + (breakMinutes * (cycleRounds - 1))
    } else {
        selectedMinutes
    }

    val endTimeFormatted = remember(totalLockDurationMinutes) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, totalLockDurationMinutes)
        }
        TimeFormatters.formatClockTime(
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun updateMinutesSnapped(newMinutes: Int) {
        val clamped = newMinutes.coerceIn(5, 180)
        val snapped = ((clamped / 5f).roundToInt() * 5).coerceIn(5, 180)
        if (snapped != selectedMinutes) {
            selectedMinutes = snapped
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
        ) {
            val isCompactWidth = maxWidth < 360.dp
            val dialSize = min(maxWidth * 0.54f, 224.dp).coerceAtLeast(164.dp)
            val countdownSize = if (isCompactWidth) 34.sp else 42.sp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isCompactWidth) 14.dp else 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FocusBrandMark()
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${strings.todayPrefix} ${TimeFormatters.formatMinutesSummary(stats.todayMinutes, strings.isPersian)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.setPersianLanguage(!prefs.isPersian) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (prefs.isPersian) "FA" else "EN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                if (!isCompactWidth) {
                                    Text(
                                        text = strings.phoneAndSmsAllowed,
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

                // Dedication Animated Heart Pill
                AnimatedHeartBadge()

                // Compact Daily Goal Progress Strip (tappable to customize daily goal)
                val goalProgress = (stats.todayMinutes.toFloat() / prefs.dailyGoalMinutes.toFloat())
                    .coerceIn(0f, 1f)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showGoalDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.dailyGoalLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${stats.todayMinutes} / ${prefs.dailyGoalMinutes} ${strings.minutesUnit}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { goalProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                // Compact Permission Banner (if missing core permissions)
                if (!permissionStatus.allCoreLockPermissionsGranted) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.13f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.lockPermissionsNeeded,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.lockPermissionsDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = onOpenSettings,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.setup,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Recent Session Banner
                lastCompleted?.let { recent ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (recent.status == SessionStatus.COMPLETED) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Shield
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (recent.status == SessionStatus.COMPLETED) {
                                        strings.sessionCompletedTitle
                                    } else {
                                        strings.sessionSavedTitle
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${recent.label} - ${TimeFormatters.formatActualDuration(recent.actualDurationSeconds, strings.isPersian)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    ShareCardGenerator.shareSession(
                                        context,
                                        recent,
                                        stats,
                                        strings.isPersian
                                    )
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = strings.share,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.dismissCompletedBanner() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.dismiss,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Interactive Tactile Timer Dial Card
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                val tickColor = MaterialTheme.colorScheme.outline

                val animatedSweep by animateFloatAsState(
                    targetValue = (selectedMinutes / 180f).coerceIn(0.03f, 1f),
                    animationSpec = tween(durationMillis = 140),
                    label = "dialSweep"
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // -5m | Interactive Touch Dial | +5m
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DialStepperButton(
                                icon = Icons.Rounded.Remove,
                                label = "-5",
                                enabled = selectedMinutes > 5,
                                onClick = { updateMinutesSnapped(selectedMinutes - 5) }
                            )

                            Spacer(modifier = Modifier.width(if (isCompactWidth) 6.dp else 12.dp))

                            Box(
                                modifier = Modifier
                                    .size(dialSize)
                                    .pointerInput(Unit) {
                                        detectTapGestures { offset ->
                                            val mins = touchOffsetToMinutes(
                                                offset = offset,
                                                width = size.width.toFloat(),
                                                height = size.height.toFloat()
                                            )
                                            updateMinutesSnapped(mins)
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val mins = touchOffsetToMinutes(
                                                offset = change.position,
                                                width = size.width.toFloat(),
                                                height = size.height.toFloat()
                                            )
                                            updateMinutesSnapped(mins)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 14.dp.toPx()
                                    val radius = (size.minDimension - strokeWidth * 1.4f) / 2f
                                    val center = Offset(size.width / 2f, size.height / 2f)

                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                primaryColor.copy(alpha = 0.16f),
                                                primaryColor.copy(alpha = 0f)
                                            ),
                                            center = center,
                                            radius = radius
                                        ),
                                        radius = radius
                                    )

                                    // 36 precision tick marks around the dial (each = 5 min)
                                    val tickInner = radius - strokeWidth * 1.12f
                                    val tickOuter = radius - strokeWidth * 0.80f
                                    for (i in 0 until 36) {
                                        val isMajor = i % 6 == 0
                                        val angle = (i * 10.0 - 90.0) * (PI / 180.0)
                                        val start = Offset(
                                            center.x + (tickInner * cos(angle)).toFloat(),
                                            center.y + (tickInner * sin(angle)).toFloat()
                                        )
                                        val end = Offset(
                                            center.x + (tickOuter * cos(angle)).toFloat(),
                                            center.y + (tickOuter * sin(angle)).toFloat()
                                        )
                                        drawLine(
                                            color = if (isMajor) {
                                                primaryColor.copy(alpha = 0.55f)
                                            } else {
                                                tickColor.copy(alpha = 0.45f)
                                            },
                                            start = start,
                                            end = end,
                                            strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }

                                    drawCircle(
                                        color = trackColor,
                                        radius = radius,
                                        style = Stroke(width = strokeWidth)
                                    )

                                    val sweepDeg = 360f * animatedSweep
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            listOf(primaryColor, secondaryColor, primaryColor)
                                        ),
                                        startAngle = -90f,
                                        sweepAngle = sweepDeg,
                                        useCenter = false,
                                        topLeft = Offset(center.x - radius, center.y - radius),
                                        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )

                                    // Draggable glowing knob handle at arc tip
                                    val knobAngle = (-90.0 + sweepDeg) * (PI / 180.0)
                                    val knobCenter = Offset(
                                        center.x + (radius * cos(knobAngle)).toFloat(),
                                        center.y + (radius * sin(knobAngle)).toFloat()
                                    )
                                    drawCircle(
                                        color = primaryColor.copy(alpha = 0.32f),
                                        radius = 14.dp.toPx(),
                                        center = knobCenter
                                    )
                                    drawCircle(
                                        color = primaryColor,
                                        radius = 9.dp.toPx(),
                                        center = knobCenter
                                    )
                                    drawCircle(
                                        color = onPrimaryColor,
                                        radius = 4.dp.toPx(),
                                        center = knobCenter
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = TimeFormatters.formatCountdown(selectedMinutes * 60L),
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontSize = countdownSize
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = 3.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "${strings.endsAtPrefix} $endTimeFormatted",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(if (isCompactWidth) 6.dp else 12.dp))

                            DialStepperButton(
                                icon = Icons.Rounded.Add,
                                label = "+5",
                                enabled = selectedMinutes < 180,
                                onClick = { updateMinutesSnapped(selectedMinutes + 5) }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = strings.dragDialHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Multiples of 5 & 10 presets: 15m, 25m, 50m, 1h, 1:30h, 2h, 3h
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            durationPresets.forEach { preset ->
                                val isSelected = selectedMinutes == preset.minutes
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedMinutes = preset.minutes
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = if (isSelected) {
                                        null
                                    } else {
                                        BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        )
                                    }
                                ) {
                                    Text(
                                        text = if (strings.isPersian) preset.faLabel else preset.enLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(
                                            horizontal = 13.dp,
                                            vertical = 8.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Unified Session Tag & Lock Options Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.sessionFocusHeader,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(labelPresets) { preset ->
                                val selected = !isCustomLabel && selectedLabel == preset.title
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        isCustomLabel = false
                                        selectedLabel = preset.title
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = preset.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = preset.title,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = isCustomLabel,
                                    onClick = { isCustomLabel = true },
                                    label = {
                                        Text(
                                            text = strings.customLabel,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        if (isCustomLabel) {
                            OutlinedTextField(
                                value = customLabel,
                                onValueChange = { customLabel = it },
                                placeholder = { Text(strings.enterFocusTitle) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )

                        // Optional Single vs Pomodoro Cycle Mode Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { isCycleMode = false },
                                shape = RoundedCornerShape(12.dp),
                                color = if (!isCycleMode) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                }
                            ) {
                                Text(
                                    text = strings.singleSessionTab,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!isCycleMode) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { isCycleMode = true },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCycleMode) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                }
                            ) {
                                Text(
                                    text = strings.pomodoroCycleTab,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCycleMode) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                )
                            }
                        }

                        if (isCycleMode) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.roundsLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(2, 3, 4, 5, 6).forEach { r ->
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { cycleRounds = r },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (cycleRounds == r) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                }
                                            ) {
                                                Text(
                                                    text = "$r",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (cycleRounds == r) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(
                                                        horizontal = 10.dp,
                                                        vertical = 5.dp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.breakMinutesLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(5, 10, 15).forEach { br ->
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { breakMinutes = br },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (breakMinutes == br) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                }
                                            ) {
                                                Text(
                                                    text = "$br${strings.minuteShort}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (breakMinutes == br) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(
                                                        horizontal = 10.dp,
                                                        vertical = 5.dp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = String.format(
                                        strings.cycleSummaryFormat,
                                        cycleRounds,
                                        selectedMinutes,
                                        breakMinutes
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FocusOptionChip(
                                modifier = Modifier.weight(1f),
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                label = strings.optionAlarmSound,
                                active = soundEnabled,
                                onClick = { soundEnabled = !soundEnabled }
                            )
                            FocusOptionChip(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Vibration,
                                label = strings.optionVibration,
                                active = vibrateEnabled,
                                onClick = { vibrateEnabled = !vibrateEnabled }
                            )
                            FocusOptionChip(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.NotificationsOff,
                                label = strings.optionSilenceAlerts,
                                active = dndEnabled,
                                onClick = { dndEnabled = !dndEnabled }
                            )
                        }
                    }
                }

                // Primary Start Focus CTA + Lock Guarantee Note
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            val labelToUse = if (isCustomLabel) {
                                customLabel.ifBlank { strings.presetDeepFocus }
                            } else {
                                selectedLabel
                            }
                            viewModel.startFocusSession(
                                label = labelToUse,
                                durationMinutes = selectedMinutes,
                                soundEnabled = soundEnabled,
                                vibrateEnabled = vibrateEnabled,
                                dndEnabled = dndEnabled,
                                isCycleMode = isCycleMode,
                                cycleRounds = cycleRounds,
                                breakMinutes = breakMinutes
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.startFocusLock,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = strings.lockRuleHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showGoalDialog) {
        val goalChoices = listOf(60, 90, 120, 150, 180, 240)
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(strings.setDailyGoalTitle) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    goalChoices.forEach { mins ->
                        FilterChip(
                            selected = prefs.dailyGoalMinutes == mins,
                            onClick = {
                                viewModel.setDailyGoalMinutes(mins)
                                showGoalDialog = false
                            },
                            label = {
                                Text(TimeFormatters.formatMinutesSummary(mins.toLong(), strings.isPersian))
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGoalDialog = false }) {
                    Text(strings.done)
                }
            }
        )
    }
}

private fun touchOffsetToMinutes(offset: Offset, width: Float, height: Float): Int {
    val dx = offset.x - width / 2f
    val dy = offset.y - height / 2f
    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
    if (deg < 0.0) deg += 360.0
    val rawMinutes = ((deg / 360.0) * 180.0).roundToInt()
    val snapped = ((rawMinutes / 5f).roundToInt() * 5)
    return if (snapped == 0) 180 else snapped.coerceIn(5, 180)
}

@Composable
private fun DialStepperButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.9f else 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun FocusBrandMark() {
    val primary = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            drawArc(
                color = primary,
                startAngle = -60f,
                sweepAngle = 300f,
                useCenter = false,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = onBg,
                radius = 2.8.dp.toPx()
            )
        }
    }
}

@Composable
private fun FocusOptionChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val content = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = container
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = content,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
