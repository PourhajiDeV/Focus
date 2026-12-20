package com.focus.app.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.focus.app.FocusApplication
import com.focus.app.data.ActiveSessionState
import com.focus.app.data.SessionPhase
import com.focus.app.service.FocusMonitorService
import com.focus.app.ui.theme.AmbientGlassBackdrop
import com.focus.app.ui.theme.FocusTheme
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.ui.theme.glassFillColor
import com.focus.app.ui.theme.glassSpecularBorder
import com.focus.app.ui.theme.realGlassBlur
import com.focus.app.util.AllowedAppsHelper
import com.focus.app.util.TimeFormatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FocusLockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockWindowFlags()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally ignore accidental back presses while focus lock is active
            }
        })

        val repo = (application as FocusApplication).repository

        setContent {
            val prefs by repo.preferences.collectAsState()
            val active by repo.activeSession.collectAsState()

            LaunchedEffect(active.isActive) {
                if (!active.isActive) {
                    finish()
                }
            }

            // Local UI countdown safety net so the timer never freezes even if an OEM delays service ticks
            LaunchedEffect(active.isActive, active.endAtMillis, active.phase) {
                while (active.isActive) {
                    repo.updateActiveRemainingSeconds()
                    delay(500L)
                }
            }

            FocusTheme(
                themeMode = prefs.themeMode,
                isPersian = prefs.isPersian
            ) {
                FocusLockScreen(
                    activeState = active,
                    antiImpulseGuardEnabled = prefs.antiImpulseGuardEnabled,
                    allowMediaInDnd = prefs.allowMediaInDnd,
                    extraAllowedPackages = prefs.extraAllowedPackages,
                    onOpenPhone = { AllowedAppsHelper.openDefaultPhone(this) },
                    onOpenSms = { AllowedAppsHelper.openDefaultSms(this) },
                    onOpenExtraApp = { pkg -> AllowedAppsHelper.openPackage(this, pkg) },
                    onToggleDnd = {
                        val toggleIntent = Intent(this, FocusMonitorService::class.java).apply {
                            action = FocusMonitorService.ACTION_TOGGLE_DND
                        }
                        startService(toggleIntent)
                    },
                    onSkipBreak = {
                        val skipIntent = Intent(this, FocusMonitorService::class.java).apply {
                            action = FocusMonitorService.ACTION_SKIP_BREAK
                        }
                        startService(skipIntent)
                    },
                    onCancelSession = { reason ->
                        val cancelIntent = Intent(this, FocusMonitorService::class.java).apply {
                            action = FocusMonitorService.ACTION_CANCEL_SESSION
                            putExtra(FocusMonitorService.EXTRA_CANCEL_REASON, reason)
                        }
                        startService(cancelIntent)
                        val homeIntent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(homeIntent)
                        finish()
                    }
                )
            }
        }
    }

    private fun configureLockWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusLockScreen(
    activeState: ActiveSessionState,
    antiImpulseGuardEnabled: Boolean,
    allowMediaInDnd: Boolean,
    extraAllowedPackages: Set<String>,
    onOpenPhone: () -> Unit,
    onOpenSms: () -> Unit,
    onOpenExtraApp: (String) -> Unit,
    onToggleDnd: () -> Unit,
    onSkipBreak: () -> Unit,
    onCancelSession: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }

    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxMediaVol = remember {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var mediaVolume by remember {
        mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }

    val extraApps = remember(extraAllowedPackages) {
        val pm = context.packageManager
        extraAllowedPackages.mapNotNull { pkg ->
            runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pkg to pm.getApplicationLabel(appInfo).toString()
            }.getOrNull()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "lockPulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val isBreak = activeState.phase == SessionPhase.BREAK
    val totalSec = activeState.plannedDurationSeconds.coerceAtLeast(1L)
    val progress = (activeState.remainingSeconds.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)

    val primary = if (isBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant

    AmbientGlassBackdrop {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
            ) {
                val dialSize = min(maxWidth * 0.64f, maxHeight * 0.35f).coerceIn(170.dp, 250.dp)
                val countdownSize = if (maxWidth < 360.dp) 36.sp else 44.sp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = 20.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Status Header
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.realGlassBlur(shape = CircleShape, blurRadius = 22.dp),
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = glassSpecularBorder(accent = primary, emphasis = 1.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isBreak) Icons.Rounded.Coffee else Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isBreak) strings.breakTimeActive else strings.focusLockActive,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (activeState.isCycleMode) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${activeState.currentRound}/${activeState.totalRounds}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = primary,
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 8.dp
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = activeState.label,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBreak) strings.breakTimeSubtitle else strings.onlyPhoneAndSmsOpen,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Center Breathing Countdown Ring
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .size(dialSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val outerStroke = 15.dp.toPx()
                            drawCircle(
                                color = primary.copy(alpha = glowAlpha * 0.2f),
                                radius = size.minDimension / 2f
                            )
                            drawCircle(
                                color = track,
                                style = Stroke(width = outerStroke)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(primary, secondary, primary)),
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (isBreak) Icons.Rounded.Coffee else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = TimeFormatters.formatCountdown(activeState.remainingSeconds),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = countdownSize
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.remaining,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Bottom Allowed Apps + Break Skip / Cancel Action
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isBreak) {
                            Button(
                                onClick = onSkipBreak,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.skipBreak)
                            }
                        } else {
                            // Clear Sound & Video Control Card
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .realGlassBlur(shape = RoundedCornerShape(24.dp), blurRadius = 26.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.Transparent,
                                border = glassSpecularBorder(accent = primary, emphasis = 1.15f)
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
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayCircle,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.videoVolumeLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(onClick = onToggleDnd),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (activeState.dndEnabled) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = 9.dp,
                                                    vertical = 5.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (activeState.dndEnabled) {
                                                        Icons.Rounded.NotificationsOff
                                                    } else {
                                                        Icons.Rounded.NotificationsActive
                                                    },
                                                    contentDescription = null,
                                                    tint = if (activeState.dndEnabled) {
                                                        primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (activeState.dndEnabled) {
                                                        if (allowMediaInDnd) {
                                                            strings.notifsMutedBadge
                                                        } else {
                                                            strings.optionSilenceAlerts
                                                        }
                                                    } else {
                                                        strings.notifsOpenBadge
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (activeState.dndEnabled) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    Slider(
                                        value = mediaVolume.toFloat(),
                                        onValueChange = { value ->
                                            val next = value.toInt().coerceIn(0, maxMediaVol)
                                            mediaVolume = next
                                            audioManager.setStreamVolume(
                                                AudioManager.STREAM_MUSIC,
                                                next,
                                                0
                                            )
                                        },
                                        valueRange = 0f..maxMediaVol.toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = primary,
                                            activeTrackColor = primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AllowedAppButton(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Phone,
                                    label = strings.phone,
                                    onClick = onOpenPhone
                                )
                                AllowedAppButton(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Sms,
                                    label = strings.messages,
                                    onClick = onOpenSms
                                )
                            }

                            if (extraApps.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(extraApps) { (pkg, appName) ->
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onOpenExtraApp(pkg) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = 12.dp,
                                                    vertical = 8.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Apps,
                                                    contentDescription = null,
                                                    tint = primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = appName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.endFocusEarly,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        val quickReasons = listOf(
            strings.quickReasonBreak,
            strings.quickReasonUrgent,
            strings.quickReasonFinished
        )
        val remainingMinutesText = TimeFormatters.formatActualDuration(
            activeState.remainingSeconds,
            strings.isPersian
        )
        val encouragement = if (strings.isPersian) {
            "فقط $remainingMinutesText باقی مانده. ${strings.endFocusDialogBody}"
        } else {
            "Only $remainingMinutesText remaining. ${strings.endFocusDialogBody}"
        }

        var holdProgress by remember { mutableFloatStateOf(0f) }
        val scope = rememberCoroutineScope()

        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(strings.endFocusDialogTitle) },
            text = {
                Column {
                    Text(
                        text = encouragement,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickReasons.forEach { reason ->
                            FilterChip(
                                selected = cancelReason == reason,
                                onClick = {
                                    cancelReason = if (cancelReason == reason) "" else reason
                                },
                                label = { Text(reason) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = { Text(strings.optionalNote) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (antiImpulseGuardEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = strings.holdToEndHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            val job = scope.launch {
                                                val totalMs = 5000L
                                                val stepMs = 50L
                                                var elapsed = 0L
                                                while (elapsed < totalMs) {
                                                    delay(stepMs)
                                                    elapsed += stepMs
                                                    holdProgress = (elapsed.toFloat() / totalMs.toFloat())
                                                        .coerceIn(0f, 1f)
                                                }
                                                showCancelDialog = false
                                                onCancelSession(cancelReason)
                                            }
                                            tryAwaitRelease()
                                            job.cancel()
                                            holdProgress = 0f
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxHeight()
                                    .fillMaxWidth(holdProgress)
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                            Text(
                                text = strings.hold5sButton,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (holdProgress > 0.5f) {
                                    MaterialTheme.colorScheme.onTertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (!antiImpulseGuardEnabled) {
                    Button(
                        onClick = {
                            showCancelDialog = false
                            onCancelSession(cancelReason)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Text(strings.saveAndEnd)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text(strings.keepFocusing)
                }
            }
        )
    }
}

@Composable
private fun AllowedAppButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
