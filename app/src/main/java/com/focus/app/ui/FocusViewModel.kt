package com.focus.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focus.app.FocusApplication
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.data.ActiveSessionState
import com.focus.app.data.AppPreferences
import com.focus.app.data.FocusAlarm
import com.focus.app.data.FocusSession
import com.focus.app.data.FocusStats
import com.focus.app.service.FocusMonitorService
import com.focus.app.util.AppUpdateManager
import com.focus.app.util.PermissionStatus
import com.focus.app.util.PermissionsHelper
import com.focus.app.util.ReleaseInfo
import com.focus.app.util.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class Available(val currentVersion: String, val release: ReleaseInfo) : UpdateUiState()
    data class UpToDate(val currentVersion: String) : UpdateUiState()
    data class Downloading(val release: ReleaseInfo, val progressPercent: Int) : UpdateUiState()
    data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : UpdateUiState()
    data class Error(val message: String) : UpdateUiState()
}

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

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    val currentAppVersion: String = AppUpdateManager.getCurrentVersionName(appContext)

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

    fun setDailyGoalMinutes(minutes: Int) {
        repository.updatePreferences { it.copy(dailyGoalMinutes = minutes.coerceIn(30, 480)) }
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

    fun checkForUpdates() {
        if (_updateState.value is UpdateUiState.Checking ||
            _updateState.value is UpdateUiState.Downloading
        ) {
            return
        }
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            when (val res = AppUpdateManager.checkForUpdate(appContext)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.value = UpdateUiState.Available(res.currentVersion, res.release)
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.value = UpdateUiState.UpToDate(res.currentVersion)
                }
                is UpdateCheckResult.Error -> {
                    _updateState.value = UpdateUiState.Error(res.message)
                }
            }
        }
    }

    fun downloadAndInstallUpdate(release: ReleaseInfo) {
        _updateState.value = UpdateUiState.Downloading(release, 0)
        viewModelScope.launch {
            val result = AppUpdateManager.downloadApk(
                context = appContext,
                downloadUrl = release.apkDownloadUrl,
                expectedBytes = release.apkSizeBytes,
                onProgress = { pct ->
                    _updateState.value = UpdateUiState.Downloading(release, pct)
                }
            )
            result.onSuccess { file ->
                _updateState.value = UpdateUiState.ReadyToInstall(release, file)
                if (AppUpdateManager.canInstallPackages(appContext)) {
                    AppUpdateManager.launchApkInstaller(appContext, file)
                } else {
                    AppUpdateManager.openInstallPermissionSettings(appContext)
                }
            }.onFailure { err ->
                _updateState.value = UpdateUiState.Error(err.message ?: "Download failed")
            }
        }
    }

    fun triggerPendingInstall() {
        val state = _updateState.value
        if (state is UpdateUiState.ReadyToInstall) {
            if (AppUpdateManager.canInstallPackages(appContext)) {
                AppUpdateManager.launchApkInstaller(appContext, state.apkFile)
            } else {
                AppUpdateManager.openInstallPermissionSettings(appContext)
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateUiState.Idle
    }
}
