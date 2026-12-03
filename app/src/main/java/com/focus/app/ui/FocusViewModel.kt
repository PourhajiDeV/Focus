package com.focus.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.focus.app.FocusApplication
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.data.ActiveSessionState
import com.focus.app.data.AppPreferences
import com.focus.app.data.FocusAlarm
import com.focus.app.data.FocusSession
import com.focus.app.data.FocusStats
import com.focus.app.service.FocusMonitorService
import com.focus.app.util.PermissionStatus
import com.focus.app.util.PermissionsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FocusViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = (application as FocusApplication).repository

    val sessions: StateFlow<List<FocusSession>> = repository.sessions
    val alarms: StateFlow<List<FocusAlarm>> = repository.alarms
    val stats: StateFlow<FocusStats> = repository.stats
    val preferences: StateFlow<AppPreferences> = repository.preferences
    val activeSession: StateFlow<ActiveSessionState> = repository.activeSession
    val lastCompletedSession: StateFlow<FocusSession?> = repository.lastCompletedSession

    private val _permissionStatus = MutableStateFlow(PermissionsHelper.getStatus(appContext))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    fun refreshPermissions() {
        _permissionStatus.value = PermissionsHelper.getStatus(appContext)
    }

    fun startFocusSession(
        label: String,
        durationMinutes: Int,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        dndEnabled: Boolean
    ) {
        val fallback = if (preferences.value.isPersian) "جلسه تمرکز" else "Focus Session"
        val cleanLabel = label.trim().ifBlank { fallback }
        val intent = Intent(appContext, FocusMonitorService::class.java).apply {
            action = FocusMonitorService.ACTION_START_SESSION
            putExtra(FocusMonitorService.EXTRA_LABEL, cleanLabel)
            putExtra(FocusMonitorService.EXTRA_DURATION_MINUTES, durationMinutes)
            putExtra(FocusMonitorService.EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(FocusMonitorService.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
            putExtra(FocusMonitorService.EXTRA_DND_ENABLED, dndEnabled)
        }
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun saveAlarm(alarm: FocusAlarm) {
        val saved = repository.saveAlarm(alarm)
        if (saved.isEnabled) {
            FocusAlarmScheduler.scheduleAlarm(appContext, saved)
        } else {
            FocusAlarmScheduler.cancelAlarm(appContext, saved.id)
        }
    }

    fun toggleAlarm(alarm: FocusAlarm, enabled: Boolean) {
        val updated = repository.saveAlarm(alarm.copy(isEnabled = enabled))
        if (enabled) {
            FocusAlarmScheduler.scheduleAlarm(appContext, updated)
        } else {
            FocusAlarmScheduler.cancelAlarm(appContext, updated.id)
        }
    }

    fun deleteAlarm(alarmId: Long) {
        FocusAlarmScheduler.cancelAlarm(appContext, alarmId)
        repository.deleteAlarm(alarmId)
    }

    fun deleteSession(sessionId: Long) {
        repository.deleteSession(sessionId)
    }

    fun clearHistory() {
        repository.clearHistory()
    }

    fun dismissCompletedBanner() {
        repository.clearLastCompletedBanner()
    }

    fun setDarkTheme(enabled: Boolean) {
        repository.updatePreferences { it.copy(darkTheme = enabled) }
    }

    fun setPersianLanguage(enabled: Boolean) {
        repository.updatePreferences {
            it.copy(
                isPersian = enabled,
                defaultLabel = if (enabled) "تمرکز عمیق" else "Deep Focus"
            )
        }
    }

    fun setDefaultSound(enabled: Boolean) {
        repository.updatePreferences { it.copy(defaultSoundEnabled = enabled) }
    }

    fun setDefaultVibrate(enabled: Boolean) {
        repository.updatePreferences { it.copy(defaultVibrateEnabled = enabled) }
    }

    fun setDefaultDnd(enabled: Boolean) {
        repository.updatePreferences { it.copy(defaultDndEnabled = enabled) }
    }
}
