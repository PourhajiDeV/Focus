package com.focus.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.focus.app.FocusApplication
import com.focus.app.R
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.ui.AlarmRingActivity

class AlarmRingService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALARM) {
            stopAlarmEffects()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val mode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_SCHEDULED_ALARM
        val alarmId = intent?.getLongExtra(FocusAlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        val sessionId = intent?.getLongExtra(EXTRA_SESSION_ID, -1L) ?: -1L
        val label = intent?.getStringExtra(FocusAlarmScheduler.EXTRA_ALARM_LABEL) ?: "Focus Time"
        val durationMinutes = intent?.getIntExtra(FocusAlarmScheduler.EXTRA_DURATION_MINUTES, 25) ?: 25
        val soundEnabled = intent?.getBooleanExtra(FocusAlarmScheduler.EXTRA_SOUND_ENABLED, true) ?: true
        val vibrateEnabled = intent?.getBooleanExtra(FocusAlarmScheduler.EXTRA_VIBRATE_ENABLED, true) ?: true
        val dndEnabled = intent?.getBooleanExtra(FocusAlarmScheduler.EXTRA_DND_ENABLED, true) ?: true
        val cycleEnabled = intent?.getBooleanExtra(FocusAlarmScheduler.EXTRA_CYCLE_ENABLED, false) ?: false
        val cycleRounds = intent?.getIntExtra(FocusAlarmScheduler.EXTRA_CYCLE_ROUNDS, 4) ?: 4
        val breakMinutes = intent?.getIntExtra(FocusAlarmScheduler.EXTRA_BREAK_MINUTES, 5) ?: 5

        val activityIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_MODE, mode)
            putExtra(FocusAlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SESSION_ID, sessionId)
            putExtra(FocusAlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(FocusAlarmScheduler.EXTRA_DURATION_MINUTES, durationMinutes)
            putExtra(FocusAlarmScheduler.EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(FocusAlarmScheduler.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
            putExtra(FocusAlarmScheduler.EXTRA_DND_ENABLED, dndEnabled)
            putExtra(FocusAlarmScheduler.EXTRA_CYCLE_ENABLED, cycleEnabled)
            putExtra(FocusAlarmScheduler.EXTRA_CYCLE_ROUNDS, cycleRounds)
            putExtra(FocusAlarmScheduler.EXTRA_BREAK_MINUTES, breakMinutes)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmRingService::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isPersian = (application as FocusApplication).repository.preferences.value.isPersian
        val notifTitle = if (mode == MODE_COMPLETION) {
            if (isPersian) "خسته نباشی، تموم شد!" else "Focus Completed"
        } else {
            if (isPersian) "وقت مطالعه رسید" else "Focus Alarm"
        }
        val notifBody = if (mode == MODE_COMPLETION) {
            if (isPersian) "$label ($durationMinutes دقیقه) تو گزارش ثبت شد" else "$label ($durationMinutes min) finished"
        } else {
            if (isPersian) "$label - $durationMinutes دقیقه آماده شروع" else "$label - $durationMinutes min ready to start"
        }
        val dismissLabel = if (isPersian) "بستن" else "Dismiss"

        val notification: Notification = NotificationCompat.Builder(this, FocusApplication.CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(notifTitle)
            .setContentText(notifBody)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, dismissLabel, stopPendingIntent)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        startActivity(activityIntent)

        stopAlarmEffects()
        if (soundEnabled) {
            startAlarmSound()
        }
        if (vibrateEnabled) {
            startVibration()
        }

        handler.removeCallbacks(autoStopRunnable)
        handler.postDelayed(autoStopRunnable, 90_000L)

        return START_NOT_STICKY
    }

    private fun startAlarmSound() {
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: return

        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmRingService, alarmUri)
                isLooping = true
                prepare()
                start()
            }
        }
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val pattern = longArrayOf(0L, 600L, 450L, 600L, 800L)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopAlarmEffects() {
        handler.removeCallbacks(autoStopRunnable)
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    override fun onDestroy() {
        stopAlarmEffects()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM_RING = "com.focus.app.ACTION_START_ALARM_RING"
        const val ACTION_STOP_ALARM = "com.focus.app.ACTION_STOP_ALARM"

        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_SESSION_ID = "extra_session_id"

        const val MODE_SCHEDULED_ALARM = "SCHEDULED_ALARM"
        const val MODE_COMPLETION = "COMPLETION"

        private const val NOTIFICATION_ID = 2002
    }
}
