package com.focus.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.focus.app.FocusApplication
import com.focus.app.service.AlarmRingService

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FocusAlarmScheduler.ACTION_TRIGGER_FOCUS_ALARM) return

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Focus:AlarmWakeLock"
        ).apply {
            acquire(10_000L)
        }

        try {
            val alarmId = intent.getLongExtra(FocusAlarmScheduler.EXTRA_ALARM_ID, -1L)
            val isSnooze = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_IS_SNOOZE, false)
            val label = intent.getStringExtra(FocusAlarmScheduler.EXTRA_ALARM_LABEL) ?: "Focus Time"
            val duration = intent.getIntExtra(FocusAlarmScheduler.EXTRA_DURATION_MINUTES, 25)
            val soundEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_SOUND_ENABLED, true)
            val vibrateEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_VIBRATE_ENABLED, true)
            val dndEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_DND_ENABLED, true)
            val cycleEnabled = intent.getBooleanExtra(FocusAlarmScheduler.EXTRA_CYCLE_ENABLED, false)
            val cycleRounds = intent.getIntExtra(FocusAlarmScheduler.EXTRA_CYCLE_ROUNDS, 4)
            val breakMinutes = intent.getIntExtra(FocusAlarmScheduler.EXTRA_BREAK_MINUTES, 5)

            val app = context.applicationContext as FocusApplication
            val repo = app.repository

            if (!isSnooze && alarmId > 0L) {
                val alarm = repo.getAlarmById(alarmId)
                if (alarm != null) {
                    if (alarm.repeatDaysMask == 0) {
                        repo.saveAlarm(alarm.copy(isEnabled = false))
                    } else {
                        FocusAlarmScheduler.scheduleAlarm(context, alarm)
                    }
                }
            }

            val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_START_ALARM_RING
                putExtra(AlarmRingService.EXTRA_MODE, AlarmRingService.MODE_SCHEDULED_ALARM)
                putExtra(FocusAlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(FocusAlarmScheduler.EXTRA_ALARM_LABEL, label)
                putExtra(FocusAlarmScheduler.EXTRA_DURATION_MINUTES, duration)
                putExtra(FocusAlarmScheduler.EXTRA_SOUND_ENABLED, soundEnabled)
                putExtra(FocusAlarmScheduler.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
                putExtra(FocusAlarmScheduler.EXTRA_DND_ENABLED, dndEnabled)
                putExtra(FocusAlarmScheduler.EXTRA_CYCLE_ENABLED, cycleEnabled)
                putExtra(FocusAlarmScheduler.EXTRA_CYCLE_ROUNDS, cycleRounds)
                putExtra(FocusAlarmScheduler.EXTRA_BREAK_MINUTES, breakMinutes)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        } finally {
            if (wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }
}
