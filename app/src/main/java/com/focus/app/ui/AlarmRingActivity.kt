package com.focus.app.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.min
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.focus.app.FocusApplication
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.service.AlarmRingService
import com.focus.app.service.FocusMonitorService
import com.focus.app.ui.components.AnimatedHeartBadge
import com.focus.app.ui.theme.FocusTheme
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.ShareCardGenerator

class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAlarmWindow()

        val mode = intent.getStringExtra(AlarmRingService.EXTRA_MODE)
            ?: AlarmRingService.MODE_SCHEDULED_ALARM
        val alarmId = intent.getLongExtra(FocusAlarmScheduler.EXTRA_ALARM_ID, -1L)
        val label = intent.getStringExtra(FocusAlarmScheduler.EXTRA_ALARM_LABEL) ?: "Focus"
        val durationMinutes = intent.getIntExtra(FocusAlarmScheduler.EXTRA_DURATION_MINUTES, 25)
        val soundEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_SOUND_ENABLED, true)
        val vibrateEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_VIBRATE_ENABLED, true)
        val dndEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_DND_ENABLED, true)
        val cycleEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_CYCLE_ENABLED, false)
        val cycleRounds = intent.getIntExtra(FocusAlarmScheduler.EXTRA_CYCLE_ROUNDS, 4)
        val breakMinutes = intent.getIntExtra(FocusAlarmScheduler.EXTRA_BREAK_MINUTES, 5)

        val repo = (application as FocusApplication).repository

        setContent {
            val prefs by repo.preferences.collectAsState()
            val stats by repo.stats.collectAsState()
            val lastSession by repo.lastCompletedSession.collectAsState()

            FocusTheme(
                darkTheme = prefs.darkTheme,
                isPersian = prefs.isPersian
            ) {
                AlarmRingScreen(
                    isCompletionMode = mode == AlarmRingService.MODE_COMPLETION,
                    label = label,
                    durationMinutes = durationMinutes,
                    onStartFocus = {
                        stopRingService()
                        val startIntent = Intent(this, FocusMonitorService::class.java).apply {
                            action = FocusMonitorService.ACTION_START_SESSION
                            putExtra(FocusMonitorService.EXTRA_LABEL, label)
                            putExtra(FocusMonitorService.EXTRA_DURATION_MINUTES, durationMinutes)
                            putExtra(FocusMonitorService.EXTRA_SOUND_ENABLED, soundEnabled)
                            putExtra(FocusMonitorService.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
                            putExtra(FocusMonitorService.EXTRA_DND_ENABLED, dndEnabled)
                            putExtra(FocusMonitorService.EXTRA_ALARM_ID, alarmId)
                            putExtra(FocusMonitorService.EXTRA_CYCLE_MODE, cycleEnabled)
                            putExtra(FocusMonitorService.EXTRA_CYCLE_ROUNDS, cycleRounds)
                            putExtra(FocusMonitorService.EXTRA_BREAK_MINUTES, breakMinutes)
                        }
                        ContextCompat.startForegroundService(this, startIntent)
                        finish()
                    },
                    onSnooze = {
                        stopRingService()
                        FocusAlarmScheduler.scheduleSnooze(
                            context = this,
                            alarmId = alarmId,
                            label = label,
                            durationMinutes = durationMinutes,
                            soundEnabled = soundEnabled,
                            vibrateEnabled = vibrateEnabled,
                            dndEnabled = dndEnabled,
                            cycleEnabled = cycleEnabled,
                            cycleRounds = cycleRounds,
                            breakMinutes = breakMinutes,
                            snoozeMinutes = 5
                        )
                        finish()
                    },
                    onShareCompletion = {
                        stopRingService()
                        val target = lastSession
                        if (target != null) {
                            ShareCardGenerator.shareSession(this, target, stats, prefs.isPersian)
                        } else {
                            ShareCardGenerator.shareSummary(this, stats, prefs.isPersian)
                        }
                        finish()
                    },
                    onDismiss = {
                        stopRingService()
                        if (mode == AlarmRingService.MODE_COMPLETION) {
                            val homeIntent = Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            startActivity(homeIntent)
                        }
                        finish()
                    }
                )
            }
        }
    }

    private fun stopRingService() {
        val stopIntent = Intent(this, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_STOP_ALARM
        }
        startService(stopIntent)
    }

    private fun configureAlarmWindow() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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

@Composable
private fun AlarmRingScreen(
    isCompletionMode: Boolean,
    label: String,
    durationMinutes: Int,
    onStartFocus: () -> Unit,
    onSnooze: () -> Unit,
    onShareCompletion: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val transition = rememberInfiniteTransition(label = "alarmPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
            ) {
                val ringSize = min(maxWidth * 0.56f, maxHeight * 0.32f).coerceIn(156.dp, 220.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = 20.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isCompletionMode) {
                        strings.alarmHeaderCompleted
                    } else {
                        strings.alarmHeaderScheduled
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                AnimatedHeartBadge()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isCompletionMode) {
                        "$durationMinutes ${strings.minutesUnit} - ${strings.alarmCompletedSub}"
                    } else {
                        "$durationMinutes ${strings.minutesUnit} - ${strings.alarmScheduledSub}"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Center Pulsing Alarm Icon
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(ringSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseR = size.minDimension / 2.6f
                    drawCircle(
                        color = primary.copy(alpha = 0.22f),
                        radius = baseR * pulse,
                        style = Stroke(width = 4.dp.toPx())
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.45f),
                        radius = baseR * 0.82f,
                        style = Stroke(width = 6.dp.toPx())
                    )
                }

                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCompletionMode) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.Alarm
                        },
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            // Bottom Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isCompletionMode) {
                    Button(
                        onClick = onShareCompletion,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.shareFocusCard, style = MaterialTheme.typography.titleMedium)
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.done, style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Button(
                        onClick = onStartFocus,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.startFocusLock, style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSnooze,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Snooze,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.snooze5m,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.dismiss,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
            }
        }
    }
}
