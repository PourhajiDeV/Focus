package com.focus.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.focus.app.ui.theme.ParallaxSectionHeader
import com.focus.app.ui.theme.glassFillColor
import com.focus.app.ui.theme.glassSpecularBorder
import com.focus.app.ui.theme.realGlassBlur
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.focus.app.data.FocusAlarm
import com.focus.app.ui.FocusViewModel
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.TimeFormatters
import kotlin.math.roundToInt

@Composable
fun AlarmsScreen(viewModel: FocusViewModel) {
    val strings = LocalStrings.current
    val alarms by viewModel.alarms.collectAsState()
    var editingAlarm by remember { mutableStateOf<FocusAlarm?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAlarm = FocusAlarm(
                        label = strings.presetStudy,
                        hour = 16,
                        minute = 0,
                        durationMinutes = 45,
                        repeatDaysMask = 0b0011111
                    )
                    showEditor = true
                },
                modifier = Modifier.padding(bottom = 86.dp),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.newFocusAlarm
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
            ParallaxSectionHeader(
                title = strings.focusAlarmsTitle,
                subtitle = strings.focusAlarmsSubtitle,
                scrollOffsetProvider = {
                    if (listState.firstVisibleItemIndex > 0) 240f
                    else listState.firstVisibleItemScrollOffset.toFloat()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (alarms.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = strings.noAlarmsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.noAlarmsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            onClick = {
                                editingAlarm = alarm
                                showEditor = true
                            },
                            onToggle = { enabled ->
                                viewModel.toggleAlarm(alarm, enabled)
                            },
                            onDelete = {
                                viewModel.deleteAlarm(alarm.id)
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(112.dp)) }
                }
            }
            }
        }
    }

    if (showEditor && editingAlarm != null) {
        AlarmEditorDialog(
            initialAlarm = editingAlarm!!,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                viewModel.saveAlarm(updated)
                showEditor = false
            }
        )
    }
}

@Composable
private fun AlarmCard(
    alarm: FocusAlarm,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val activeAlpha = if (alarm.isEnabled) 1f else 0.55f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .realGlassBlur(shape = RoundedCornerShape(26.dp), blurRadius = 26.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        border = glassSpecularBorder(
            accent = if (alarm.isEnabled) MaterialTheme.colorScheme.primary else null,
            emphasis = 1.1f
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = TimeFormatters.formatClockTime(alarm.hour, alarm.minute),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = activeAlpha)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = activeAlpha)
                    ) {
                        val badgeText = if (alarm.cycleEnabled) {
                            "${alarm.cycleRounds}x${alarm.durationMinutes} ${strings.minuteShort}"
                        } else {
                            "${alarm.durationMinutes} ${strings.minutesUnit}"
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = alarm.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = activeAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = TimeFormatters.formatRepeatMask(alarm.repeatDaysMask, strings.isPersian),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = activeAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (alarm.soundEnabled) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (alarm.vibrateEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (alarm.dndEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditorDialog(
    initialAlarm: FocusAlarm,
    onDismiss: () -> Unit,
    onSave: (FocusAlarm) -> Unit
) {
    val strings = LocalStrings.current
    val timeState = rememberTimePickerState(
        initialHour = initialAlarm.hour,
        initialMinute = initialAlarm.minute,
        is24Hour = true
    )

    var label by remember { mutableStateOf(initialAlarm.label) }
    var durationMinutes by remember { mutableIntStateOf(initialAlarm.durationMinutes) }
    var repeatMask by remember { mutableIntStateOf(initialAlarm.repeatDaysMask) }
    var soundEnabled by remember { mutableStateOf(initialAlarm.soundEnabled) }
    var vibrateEnabled by remember { mutableStateOf(initialAlarm.vibrateEnabled) }
    var dndEnabled by remember { mutableStateOf(initialAlarm.dndEnabled) }
    var cycleEnabled by remember { mutableStateOf(initialAlarm.cycleEnabled) }
    var cycleRounds by remember { mutableIntStateOf(initialAlarm.cycleRounds) }
    var breakMinutes by remember { mutableIntStateOf(initialAlarm.breakMinutes) }

    val durationPresets = listOf(15, 25, 50, 60, 90)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (initialAlarm.id == 0L) strings.newFocusAlarm else strings.editFocusAlarm,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    TimeInput(state = timeState)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(strings.alarmLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${strings.focusDurationPrefix} $durationMinutes ${strings.minutesUnit}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Start)
                )
                Slider(
                    value = durationMinutes.toFloat(),
                    onValueChange = {
                        durationMinutes = ((it / 5f).roundToInt() * 5).coerceIn(5, 180)
                    },
                    valueRange = 5f..180f
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    durationPresets.forEach { preset ->
                        FilterChip(
                            selected = durationMinutes == preset,
                            onClick = { durationMinutes = preset },
                            label = { Text("$preset ${strings.minuteShort}") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = strings.repeatDays,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    strings.dayShortLabels.forEach { (dayLabel, bitIndex) ->
                        val isDayOn = (repeatMask and (1 shl bitIndex)) != 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .sizeIn(maxWidth = 36.dp, maxHeight = 36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDayOn) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .clickable {
                                    repeatMask = repeatMask xor (1 shl bitIndex)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDayOn) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.alarmSoundRow, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.vibrationRow, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = vibrateEnabled, onCheckedChange = { vibrateEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.silenceOtherAppsRow, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = dndEnabled, onCheckedChange = { dndEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.pomodoroCycleRow, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = cycleEnabled, onCheckedChange = { cycleEnabled = it })
                }

                if (cycleEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.roundsLabel, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3, 4, 5, 6).forEach { r ->
                                FilterChip(
                                    selected = cycleRounds == r,
                                    onClick = { cycleRounds = r },
                                    label = { Text("$r") }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.breakMinutesLabel, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 15).forEach { br ->
                                FilterChip(
                                    selected = breakMinutes == br,
                                    onClick = { breakMinutes = br },
                                    label = { Text("$br${strings.minuteShort}") }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialAlarm.copy(
                            label = label.trim().ifBlank { strings.focusAlarmsTitle },
                            hour = timeState.hour,
                            minute = timeState.minute,
                            repeatDaysMask = repeatMask,
                            durationMinutes = durationMinutes,
                            isEnabled = true,
                            soundEnabled = soundEnabled,
                            vibrateEnabled = vibrateEnabled,
                            dndEnabled = dndEnabled,
                            cycleEnabled = cycleEnabled,
                            cycleRounds = cycleRounds,
                            breakMinutes = breakMinutes
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
