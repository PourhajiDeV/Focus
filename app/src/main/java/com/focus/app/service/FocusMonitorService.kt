package com.focus.app.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.focus.app.FocusApplication
import com.focus.app.R
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.data.FocusRepository
import com.focus.app.data.SessionStatus
import com.focus.app.ui.FocusLockActivity
import com.focus.app.util.AllowedAppsHelper
import com.focus.app.util.PermissionsHelper
import com.focus.app.util.TimeFormatters

class FocusMonitorService : Service() {

    private lateinit var repository: FocusRepository
    private val handler = Handler(Looper.getMainLooper())
    private var allowedPackages: Set<String> = emptySet()
    private var lastLockLaunchMillis = 0L
    private var lastCountdownTickSecond = -1L
    private var isMonitoring = false

    private val monitorRunnable = object : Runnable {
        override fun run() {
            if (!isMonitoring) return

            val state = repository.activeSession.value
            if (!state.isActive) {
                stopFocusMonitoring()
                return
            }

            repository.updateActiveRemainingSeconds()
            val updated = repository.activeSession.value

            if (updated.remainingSeconds <= 0L) {
                completeSessionAndNotify()
                return
            }

            if (updated.remainingSeconds != lastCountdownTickSecond) {
                lastCountdownTickSecond = updated.remainingSeconds
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildNotification(updated.label, updated.remainingSeconds))
            }

            enforcePhoneAndSmsOnlyLock()
            handler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = (application as FocusApplication).repository
        allowedPackages = AllowedAppsHelper.getAllowedPackages(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SESSION -> {
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "Focus Session"
                val durationMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25)
                val soundEnabled = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)
                val vibrateEnabled = intent.getBooleanExtra(EXTRA_VIBRATE_ENABLED, true)
                val dndEnabled = intent.getBooleanExtra(EXTRA_DND_ENABLED, true)
                val alarmIdRaw = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                val alarmId = if (alarmIdRaw > 0L) alarmIdRaw else null

                allowedPackages = AllowedAppsHelper.getAllowedPackages(this)
                val active = repository.startActiveSession(
                    label = label,
                    durationMinutes = durationMinutes,
                    soundEnabled = soundEnabled,
                    vibrateEnabled = vibrateEnabled,
                    dndEnabled = dndEnabled,
                    alarmId = alarmId
                )
                if (active.dndEnabled) {
                    enableFocusDnd()
                }
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(active.label, active.remainingSeconds)
                )
                startLoop()
                bringLockScreenToFront(force = true)
            }

            ACTION_RESUME_SESSION, null -> {
                val active = repository.activeSession.value
                if (!active.isActive) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                allowedPackages = AllowedAppsHelper.getAllowedPackages(this)
                if (active.dndEnabled) {
                    enableFocusDnd()
                }
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(active.label, active.remainingSeconds)
                )
                startLoop()
            }

            ACTION_CANCEL_SESSION -> {
                val reason = intent.getStringExtra(EXTRA_CANCEL_REASON) ?: ""
                repository.finishActiveSession(SessionStatus.CANCELLED, reason)
                restoreDndIfNeeded()
                stopFocusMonitoring()
            }
        }

        return START_STICKY
    }

    private fun startLoop() {
        if (!isMonitoring) {
            isMonitoring = true
            lastCountdownTickSecond = -1L
            handler.removeCallbacks(monitorRunnable)
            handler.post(monitorRunnable)
        }
    }

    private fun stopFocusMonitoring() {
        isMonitoring = false
        handler.removeCallbacks(monitorRunnable)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun completeSessionAndNotify() {
        val active = repository.activeSession.value
        val savedSession = repository.finishActiveSession(SessionStatus.COMPLETED)
        restoreDndIfNeeded()
        isMonitoring = false
        handler.removeCallbacks(monitorRunnable)
        stopForeground(STOP_FOREGROUND_REMOVE)

        if (savedSession != null) {
            val ringIntent = Intent(this, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_START_ALARM_RING
                putExtra(AlarmRingService.EXTRA_MODE, AlarmRingService.MODE_COMPLETION)
                putExtra(AlarmRingService.EXTRA_SESSION_ID, savedSession.id)
                putExtra(FocusAlarmScheduler.EXTRA_ALARM_LABEL, savedSession.label)
                putExtra(
                    FocusAlarmScheduler.EXTRA_DURATION_MINUTES,
                    savedSession.plannedDurationMinutes
                )
                putExtra(FocusAlarmScheduler.EXTRA_SOUND_ENABLED, active.soundEnabled)
                putExtra(FocusAlarmScheduler.EXTRA_VIBRATE_ENABLED, active.vibrateEnabled)
            }
            ContextCompat.startForegroundService(this, ringIntent)
        }

        stopSelf()
    }

    private fun enforcePhoneAndSmsOnlyLock() {
        if (!PermissionsHelper.hasUsageStatsPermission(this)) return

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!powerManager.isInteractive) return

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguardManager.isKeyguardLocked) return

        val foregroundPkg = detectForegroundPackage() ?: return
        if (allowedPackages.contains(foregroundPkg)) return

        bringLockScreenToFront(force = false)
    }

    private fun detectForegroundPackage(): String? {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val beginTime = endTime - 4000L

        var latestPackage: String? = null
        var latestTimestamp = 0L

        val events = usageStatsManager.queryEvents(beginTime, endTime)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            @Suppress("DEPRECATION")
            val isForegroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            if (isForegroundEvent && event.timeStamp >= latestTimestamp) {
                latestTimestamp = event.timeStamp
                latestPackage = event.packageName
            }
        }

        if (latestPackage != null) return latestPackage

        // Fallback if no event occurred inside the short window
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            endTime - 60_000L,
            endTime
        )
        return stats?.maxByOrNull { it.lastTimeUsed }?.packageName
    }

    private fun bringLockScreenToFront(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastLockLaunchMillis < LOCK_RELAUNCH_COOLDOWN_MS) return
        lastLockLaunchMillis = now

        if (force || Settings.canDrawOverlays(this)) {
            val lockIntent = Intent(this, FocusLockActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                )
            }
            runCatching { startActivity(lockIntent) }
        }
    }

    private fun enableFocusDnd() {
        val nm = getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return
        val currentFilter = nm.currentInterruptionFilter
        repository.saveDndSnapshot(currentFilter)

        val policy = NotificationManager.Policy(
            NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
                NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES or
                NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS or
                NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS,
            NotificationManager.Policy.PRIORITY_SENDERS_ANY,
            NotificationManager.Policy.PRIORITY_SENDERS_ANY
        )
        runCatching {
            nm.notificationPolicy = policy
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
    }

    private fun restoreDndIfNeeded() {
        val previous = repository.consumeDndSnapshot() ?: return
        val nm = getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return
        runCatching {
            nm.setInterruptionFilter(previous)
        }
    }

    private fun buildNotification(label: String, remainingSeconds: Long): Notification {
        val lockIntent = Intent(this, FocusLockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            lockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isPersian = repository.preferences.value.isPersian
        val contentText = if (isPersian) {
            "قفل تمرکز فعال است. تلفن و پیامک باز هستند."
        } else {
            "Focus Lock active. Phone & SMS allowed."
        }

        return NotificationCompat.Builder(this, FocusApplication.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$label - ${TimeFormatters.formatCountdown(remainingSeconds)}")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(pendingIntent)
            .build()
    }

    override fun onDestroy() {
        isMonitoring = false
        handler.removeCallbacks(monitorRunnable)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_SESSION = "com.focus.app.ACTION_START_SESSION"
        const val ACTION_RESUME_SESSION = "com.focus.app.ACTION_RESUME_SESSION"
        const val ACTION_CANCEL_SESSION = "com.focus.app.ACTION_CANCEL_SESSION"

        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_VIBRATE_ENABLED = "extra_vibrate_enabled"
        const val EXTRA_DND_ENABLED = "extra_dnd_enabled"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_CANCEL_REASON = "extra_cancel_reason"

        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 450L
        private const val LOCK_RELAUNCH_COOLDOWN_MS = 900L
    }
}
