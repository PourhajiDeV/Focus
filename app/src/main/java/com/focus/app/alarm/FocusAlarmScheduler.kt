package com.focus.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.focus.app.data.FocusAlarm
import com.focus.app.ui.MainActivity
import java.util.Calendar

object FocusAlarmScheduler {

    const val ACTION_TRIGGER_FOCUS_ALARM = "com.focus.app.ACTION_TRIGGER_FOCUS_ALARM"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
    const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
    const val EXTRA_VIBRATE_ENABLED = "extra_vibrate_enabled"
    const val EXTRA_DND_ENABLED = "extra_dnd_enabled"
    const val EXTRA_CYCLE_ENABLED = "extra_cycle_enabled"
    const val EXTRA_CYCLE_ROUNDS = "extra_cycle_rounds"
    const val EXTRA_BREAK_MINUTES = "extra_break_minutes"

    private const val SNOOZE_REQUEST_OFFSET = 900_000

    fun scheduleAlarm(context: Context, alarm: FocusAlarm) {
        if (!alarm.isEnabled) {
            cancelAlarm(context, alarm.id)
            return
        }

        val triggerAtMillis = computeNextTriggerMillis(alarm)
        val pendingIntent = buildTriggerPendingIntent(
            context = context,
            requestCode = alarm.id.toInt(),
            alarmId = alarm.id,
            isSnooze = false,
            label = alarm.label,
            durationMinutes = alarm.durationMinutes,
            soundEnabled = alarm.soundEnabled,
            vibrateEnabled = alarm.vibrateEnabled,
            dndEnabled = alarm.dndEnabled,
            cycleEnabled = alarm.cycleEnabled,
            cycleRounds = alarm.cycleRounds,
            breakMinutes = alarm.breakMinutes
        )

        scheduleExact(context, triggerAtMillis, pendingIntent)
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Long,
        label: String,
        durationMinutes: Int,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        dndEnabled: Boolean,
        cycleEnabled: Boolean = false,
        cycleRounds: Int = 4,
        breakMinutes: Int = 5,
        snoozeMinutes: Int = 5
    ) {
        val triggerAtMillis = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val requestCode = SNOOZE_REQUEST_OFFSET + alarmId.toInt().coerceAtLeast(1)
        val pendingIntent = buildTriggerPendingIntent(
            context = context,
            requestCode = requestCode,
            alarmId = alarmId,
            isSnooze = true,
            label = label,
            durationMinutes = durationMinutes,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled,
            dndEnabled = dndEnabled,
            cycleEnabled = cycleEnabled,
            cycleRounds = cycleRounds,
            breakMinutes = breakMinutes
        )
        scheduleExact(context, triggerAtMillis, pendingIntent)
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_FOCUS_ALARM
        }
        val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        PendingIntent.getBroadcast(context, alarmId.toInt(), intent, flags)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
        val snoozeCode = SNOOZE_REQUEST_OFFSET + alarmId.toInt().coerceAtLeast(1)
        PendingIntent.getBroadcast(context, snoozeCode, intent, flags)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    fun rescheduleAllEnabled(context: Context, alarms: List<FocusAlarm>) {
        alarms.forEach { alarm ->
            if (alarm.isEnabled) {
                scheduleAlarm(context, alarm)
            }
        }
    }

    fun computeNextTriggerMillis(alarm: FocusAlarm, fromMillis: Long = System.currentTimeMillis()): Long {
        val base = Calendar.getInstance().apply {
            timeInMillis = fromMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDaysMask == 0) {
            if (base.timeInMillis <= fromMillis) {
                base.add(Calendar.DAY_OF_YEAR, 1)
            }
            return base.timeInMillis
        }

        // Check today + next 7 days
        for (offset in 0..7) {
            val candidate = (base.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            if (candidate.timeInMillis <= fromMillis) continue
            val bitIndex = calendarDayToBitIndex(candidate.get(Calendar.DAY_OF_WEEK))
            if ((alarm.repeatDaysMask and (1 shl bitIndex)) != 0) {
                return candidate.timeInMillis
            }
        }

        base.add(Calendar.DAY_OF_YEAR, 1)
        return base.timeInMillis
    }

    private fun calendarDayToBitIndex(calendarDayOfWeek: Int): Int {
        return when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    private fun buildTriggerPendingIntent(
        context: Context,
        requestCode: Int,
        alarmId: Long,
        isSnooze: Boolean,
        label: String,
        durationMinutes: Int,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        dndEnabled: Boolean,
        cycleEnabled: Boolean,
        cycleRounds: Int,
        breakMinutes: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_FOCUS_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
            putExtra(EXTRA_ALARM_LABEL, label)
            putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
            putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(EXTRA_VIBRATE_ENABLED, vibrateEnabled)
            putExtra(EXTRA_DND_ENABLED, dndEnabled)
            putExtra(EXTRA_CYCLE_ENABLED, cycleEnabled)
            putExtra(EXTRA_CYCLE_ROUNDS, cycleRounds)
            putExtra(EXTRA_BREAK_MINUTES, breakMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleExact(
        context: Context,
        triggerAtMillis: Long,
        operation: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            alarmManager.setAlarmClock(info, operation)
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operation
            )
        }
    }
}
