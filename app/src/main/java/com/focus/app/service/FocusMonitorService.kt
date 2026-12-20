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
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.focus.app.FocusApplication
import com.focus.app.R
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.data.ActiveSessionState
import com.focus.app.data.AppBlockRule
import com.focus.app.data.FocusRepository
import com.focus.app.data.SessionPhase
import com.focus.app.data.SessionStatus
import com.focus.app.ui.AppBlockedActivity
import com.focus.app.ui.FocusLockActivity
import com.focus.app.ui.MainActivity
import com.focus.app.util.AllowedAppsHelper
import com.focus.app.util.AppBlockHelper
import com.focus.app.util.PermissionsHelper
import com.focus.app.util.TimeFormatters
import com.focus.app.widget.FocusWidgetProvider

class FocusMonitorService : Service() {

    private lateinit var repository: FocusRepository
    private val handler = Handler(Looper.getMainLooper())
    private var allowedPackages: Set<String> = emptySet()
    private var lastLockLaunchMillis = 0L
    private var lastBlockLaunchMillis = 0L
    private var lastBlockedPkg: String? = null
    private var lastBlockedCountMillis = 0L
    private var lastCountdownTickSecond = -1L
    private var lastBlockerNotifCount = -1
    private var isMonitoring = false

    private val monitorRunnable = object : Runnable {
        override fun run() {
            if (!isMonitoring) return

            val state = repository.activeSession.value
            if (state.isActive) {
                repository.updateActiveRemainingSeconds()
                val updated = repository.activeSession.value

                if (updated.remainingSeconds <= 0L) {
                    handlePhaseTimeout(updated)
                    return
                }

                if (updated.remainingSeconds != lastCountdownTickSecond) {
                    lastCountdownTickSecond = updated.remainingSeconds
                    val nm = getSystemService(NotificationManager::class.java)
                    nm.notify(NOTIFICATION_ID, buildNotification(updated))
                }

                if (updated.phase == SessionPhase.FOCUS) {
                    enforcePhoneAndSmsOnlyLock()
                }
                handler.postDelayed(this, POLL_INTERVAL_MS)
            } else if (repository.hasEnabledBlockRules()) {
                val enabledCount = repository.blockRules.value.count { it.isEnabled }
                if (enabledCount != lastBlockerNotifCount) {
                    lastBlockerNotifCount = enabledCount
                    val nm = getSystemService(NotificationManager::class.java)
                    nm.notify(NOTIFICATION_ID, buildBlockerNotification(enabledCount))
                }
                enforceWeeklyAppBlocks()
                handler.postDelayed(this, BLOCKER_POLL_INTERVAL_MS)
            } else {
                stopFocusMonitoring()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = (application as FocusApplication).repository
        refreshAllowedPackages()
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
                val isCycleMode = intent.getBooleanExtra(EXTRA_CYCLE_MODE, false)
                val totalRounds = intent.getIntExtra(EXTRA_CYCLE_ROUNDS, 1)
                val breakMinutes = intent.getIntExtra(EXTRA_BREAK_MINUTES, 5)

                refreshAllowedPackages()
                val active = repository.startActiveSession(
                    label = label,
                    durationMinutes = durationMinutes,
                    soundEnabled = soundEnabled,
                    vibrateEnabled = vibrateEnabled,
                    dndEnabled = dndEnabled,
                    alarmId = alarmId,
                    isCycleMode = isCycleMode,
                    totalRounds = totalRounds,
                    breakMinutes = breakMinutes
                )
                if (active.dndEnabled) {
                    enableFocusDnd()
                }
                startForeground(NOTIFICATION_ID, buildNotification(active))
                startLoop()
                bringLockScreenToFront(force = true)
                FocusWidgetProvider.refreshAllWidgets(this)
            }

            ACTION_RESUME_SESSION, null -> {
                val active = repository.activeSession.value
                if (active.isActive) {
                    refreshAllowedPackages()
                    if (active.dndEnabled && active.phase == SessionPhase.FOCUS) {
                        enableFocusDnd()
                    }
                    startForeground(NOTIFICATION_ID, buildNotification(active))
                    startLoop()
                    FocusWidgetProvider.refreshAllWidgets(this)
                } else if (repository.hasEnabledBlockRules()) {
                    val count = repository.blockRules.value.count { it.isEnabled }
                    lastBlockerNotifCount = count
                    startForeground(NOTIFICATION_ID, buildBlockerNotification(count))
                    startLoop()
                } else {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }

            ACTION_SYNC_BLOCKER -> {
                val active = repository.activeSession.value
                if (active.isActive) {
                    refreshAllowedPackages()
                    startForeground(NOTIFICATION_ID, buildNotification(active))
                    startLoop()
                } else if (repository.hasEnabledBlockRules()) {
                    val count = repository.blockRules.value.count { it.isEnabled }
                    lastBlockerNotifCount = count
                    startForeground(NOTIFICATION_ID, buildBlockerNotification(count))
                    startLoop()
                } else {
                    stopFocusMonitoring()
                    return START_NOT_STICKY
                }
            }

            ACTION_SKIP_BREAK -> {
                val active = repository.activeSession.value
                if (active.isActive && active.phase == SessionPhase.BREAK) {
                    val nextRound = repository.startNextFocusRound()
                    if (nextRound != null) {
                        refreshAllowedPackages()
                        if (nextRound.dndEnabled) enableFocusDnd()
                        playTransitionCue(nextRound.soundEnabled, nextRound.vibrateEnabled)
                        val nm = getSystemService(NotificationManager::class.java)
                        nm.notify(NOTIFICATION_ID, buildNotification(nextRound))
                        bringLockScreenToFront(force = true)
                        FocusWidgetProvider.refreshAllWidgets(this)
                    }
                }
            }

            ACTION_REFRESH_ALLOWED -> {
                refreshAllowedPackages()
            }

            ACTION_TOGGLE_DND -> {
                val active = repository.activeSession.value
                if (active.isActive) {
                    val nextDnd = !active.dndEnabled
                    repository.setActiveDndEnabled(nextDnd)
                    if (nextDnd) {
                        enableFocusDnd()
                    } else {
                        restoreDndIfNeeded()
                    }
                }
            }

            ACTION_CANCEL_SESSION -> {
                val reason = intent.getStringExtra(EXTRA_CANCEL_REASON) ?: ""
                repository.finishActiveSession(SessionStatus.CANCELLED, reason)
                restoreDndIfNeeded()
                FocusWidgetProvider.refreshAllWidgets(this)
                isMonitoring = false
                handler.removeCallbacks(monitorRunnable)
                transitionToBlockerOrStop()
            }
        }

        return START_STICKY
    }

    private fun refreshAllowedPackages() {
        allowedPackages = AllowedAppsHelper.getAllowedPackages(
            this,
            repository.preferences.value.extraAllowedPackages
        )
    }

    private fun startLoop() {
        isMonitoring = true
        lastCountdownTickSecond = -1L
        lastBlockerNotifCount = -1
        handler.removeCallbacks(monitorRunnable)
        handler.post(monitorRunnable)
    }

    private fun stopFocusMonitoring() {
        isMonitoring = false
        handler.removeCallbacks(monitorRunnable)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun transitionToBlockerOrStop() {
        isMonitoring = false
        handler.removeCallbacks(monitorRunnable)
        if (repository.hasEnabledBlockRules()) {
            val count = repository.blockRules.value.count { it.isEnabled }
            lastBlockerNotifCount = count
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIFICATION_ID, buildBlockerNotification(count))
            startLoop()
        } else {
            stopFocusMonitoring()
        }
    }

    private fun handlePhaseTimeout(state: ActiveSessionState) {
        if (state.isCycleMode && state.phase == SessionPhase.FOCUS && state.currentRound < state.totalRounds) {
            val breakState = repository.startBreakPhase()
            if (breakState != null) {
                restoreDndIfNeeded()
                playTransitionCue(breakState.soundEnabled, breakState.vibrateEnabled)
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildNotification(breakState))
                FocusWidgetProvider.refreshAllWidgets(this)
                handler.postDelayed(monitorRunnable, POLL_INTERVAL_MS)
                return
            }
        } else if (state.isCycleMode && state.phase == SessionPhase.BREAK) {
            val nextRound = repository.startNextFocusRound()
            if (nextRound != null) {
                refreshAllowedPackages()
                if (nextRound.dndEnabled) enableFocusDnd()
                playTransitionCue(nextRound.soundEnabled, nextRound.vibrateEnabled)
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildNotification(nextRound))
                bringLockScreenToFront(force = true)
                FocusWidgetProvider.refreshAllWidgets(this)
                handler.postDelayed(monitorRunnable, POLL_INTERVAL_MS)
                return
            }
        }

        completeSessionAndNotify()
    }

    private fun playTransitionCue(soundEnabled: Boolean, vibrateEnabled: Boolean) {
        if (soundEnabled) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(this, uri)?.play()
            }
        }
        if (vibrateEnabled) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(400L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun completeSessionAndNotify() {
        val active = repository.activeSession.value
        val savedSession = repository.finishActiveSession(SessionStatus.COMPLETED)
        restoreDndIfNeeded()
        FocusWidgetProvider.refreshAllWidgets(this)
        isMonitoring = false
        handler.removeCallbacks(monitorRunnable)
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

        transitionToBlockerOrStop()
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

    private fun enforceWeeklyAppBlocks() {
        if (!PermissionsHelper.hasUsageStatsPermission(this)) return
        if (!Settings.canDrawOverlays(this)) return

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!powerManager.isInteractive) return

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguardManager.isKeyguardLocked) return

        val foregroundPkg = detectForegroundPackage() ?: return
        if (foregroundPkg == packageName) return

        val now = System.currentTimeMillis()
        val matchingRule = repository.blockRules.value.firstOrNull { rule ->
            rule.packageName == foregroundPkg && AppBlockHelper.isCurrentlyBlocked(rule, now)
        } ?: return

        if (now - lastBlockLaunchMillis < BLOCK_RELAUNCH_COOLDOWN_MS) return
        lastBlockLaunchMillis = now

        if (foregroundPkg != lastBlockedPkg || now - lastBlockedCountMillis > BLOCK_ATTEMPT_COOLDOWN_MS) {
            lastBlockedPkg = foregroundPkg
            lastBlockedCountMillis = now
            repository.recordBlockedAttempt(matchingRule.id)
        }

        launchBlockedOverlay(matchingRule)
    }

    private fun launchBlockedOverlay(rule: AppBlockRule) {
        val blockedIntent = Intent(this, AppBlockedActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(AppBlockedActivity.EXTRA_RULE_ID, rule.id)
            putExtra(AppBlockedActivity.EXTRA_APP_NAME, rule.appName)
        }
        runCatching { startActivity(blockedIntent) }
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

        val allowMedia = repository.preferences.value.allowMediaInDnd
        val baseCategories = NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
            NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES or
            NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS or
            NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS

        val policy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val categories = if (allowMedia) {
                baseCategories or NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA
            } else {
                baseCategories
            }
            NotificationManager.Policy(
                categories,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK
            )
        } else {
            NotificationManager.Policy(
                baseCategories,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY
            )
        }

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

    private fun buildNotification(state: ActiveSessionState): Notification {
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
        val countdown = TimeFormatters.formatCountdown(state.remainingSeconds)

        val title = if (state.isCycleMode) {
            val roundTag = if (isPersian) {
                "دور ${state.currentRound}/${state.totalRounds}"
            } else {
                "Round ${state.currentRound}/${state.totalRounds}"
            }
            val phaseTag = if (state.phase == SessionPhase.BREAK) {
                if (isPersian) "استراحت" else "Break"
            } else {
                state.label
            }
            "$phaseTag ($roundTag) - $countdown"
        } else {
            "${state.label} - $countdown"
        }

        val contentText = if (state.phase == SessionPhase.BREAK) {
            if (isPersian) {
                "وقت استراحته، گوشی موقتاً آزاده."
            } else {
                "Break time. Apps temporarily unlocked."
            }
        } else {
            if (isPersian) {
                "گوشی قفله؛ فقط تماس و پیامک بازه."
            } else {
                "Focus Lock active. Phone & SMS allowed."
            }
        }

        val builder = NotificationCompat.Builder(this, FocusApplication.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(pendingIntent)

        if (state.phase == SessionPhase.BREAK) {
            val skipIntent = Intent(this, FocusMonitorService::class.java).apply {
                action = ACTION_SKIP_BREAK
            }
            val skipPending = PendingIntent.getService(
                this,
                NOTIFICATION_ID + 2,
                skipIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, if (isPersian) "رد کردن استراحت" else "Skip Break", skipPending)
        }

        return builder.build()
    }

    private fun buildBlockerNotification(enabledRulesCount: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_OPEN_TAB, 1)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID + 10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isPersian = repository.preferences.value.isPersian
        val title = if (isPersian) "محافظ هفتگی برنامه‌ها فعاله" else "Weekly App Blocker Active"
        val content = if (isPersian) {
            "$enabledRulesCount برنامه طبق برنامه هفتگی تحت مراقبته"
        } else {
            "Monitoring $enabledRulesCount scheduled app rule(s)"
        }

        return NotificationCompat.Builder(this, FocusApplication.CHANNEL_BLOCKER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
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
        const val ACTION_SKIP_BREAK = "com.focus.app.ACTION_SKIP_BREAK"
        const val ACTION_REFRESH_ALLOWED = "com.focus.app.ACTION_REFRESH_ALLOWED"
        const val ACTION_TOGGLE_DND = "com.focus.app.ACTION_TOGGLE_DND"
        const val ACTION_SYNC_BLOCKER = "com.focus.app.ACTION_SYNC_BLOCKER"

        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_VIBRATE_ENABLED = "extra_vibrate_enabled"
        const val EXTRA_DND_ENABLED = "extra_dnd_enabled"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_CANCEL_REASON = "extra_cancel_reason"
        const val EXTRA_CYCLE_MODE = "extra_cycle_mode"
        const val EXTRA_CYCLE_ROUNDS = "extra_cycle_rounds"
        const val EXTRA_BREAK_MINUTES = "extra_break_minutes"

        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 450L
        private const val BLOCKER_POLL_INTERVAL_MS = 800L
        private const val LOCK_RELAUNCH_COOLDOWN_MS = 900L
        private const val BLOCK_RELAUNCH_COOLDOWN_MS = 900L
        private const val BLOCK_ATTEMPT_COOLDOWN_MS = 3500L
    }
}
