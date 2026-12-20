package com.focus.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focus.app.FocusApplication
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.data.ActiveSessionState
import com.focus.app.data.AppBlockRule
import com.focus.app.data.AppPreferences
import com.focus.app.data.AppThemeMode
import com.focus.app.data.DailyFocusPoint
import com.focus.app.data.FocusAlarm
import com.focus.app.data.FocusSession
import com.focus.app.data.FocusStats
import com.focus.app.data.TopicFocusStat
import com.focus.app.service.FocusMonitorService
import com.focus.app.util.AppUpdateManager
import com.focus.app.util.PermissionStatus
import com.focus.app.util.PermissionsHelper
import com.focus.app.util.ReleaseInfo
import com.focus.app.util.UpdateCheckResult
import com.focus.app.widget.FocusWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class Available(val currentVersion: String, val release: ReleaseInfo) : UpdateUiState()
    data class Downloading(
        val release: ReleaseInfo,
        val percent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState()
    data class DownloadCompleted(
        val release: ReleaseInfo,
        val fileName: String
    ) : UpdateUiState()
    data class UpToDate(val currentVersion: String) : UpdateUiState()
    data class Error(val message: String) : UpdateUiState()
}

class FocusViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = (application as FocusApplication).repository

    val sessions: StateFlow<List<FocusSession>> = repository.sessions
    val alarms: StateFlow<List<FocusAlarm>> = repository.alarms
    val blockRules: StateFlow<List<AppBlockRule>> = repository.blockRules
    val stats: StateFlow<FocusStats> = repository.stats
    val preferences: StateFlow<AppPreferences> = repository.preferences
    val activeSession: StateFlow<ActiveSessionState> = repository.activeSession
    val lastCompletedSession: StateFlow<FocusSession?> = repository.lastCompletedSession

    val weeklyPoints: StateFlow<List<DailyFocusPoint>> =
        combine(sessions, preferences) { _, prefs ->
            repository.getLast7DaysPoints(prefs.isPersian)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            repository.getLast7DaysPoints(preferences.value.isPersian)
        )

    val topicBreakdown: StateFlow<List<TopicFocusStat>> =
        sessions.map {
            repository.getTopicBreakdown()
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            repository.getTopicBreakdown()
        )

    private val _permissionStatus = MutableStateFlow(PermissionsHelper.getStatus(appContext))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _showHeartRain = MutableStateFlow(false)
    val showHeartRain: StateFlow<Boolean> = _showHeartRain.asStateFlow()

    val currentAppVersion: String = AppUpdateManager.getCurrentVersionName(appContext)
    private var launchUpdateCheckDone = false
    private var downloadJob: Job? = null

    fun refreshPermissions() {
        _permissionStatus.value = PermissionsHelper.getStatus(appContext)
    }

    fun maybeAutoCheckUpdatesOnLaunch() {
        if (launchUpdateCheckDone) return
        launchUpdateCheckDone = true
        if (!preferences.value.autoCheckUpdates) return
        if (!AppUpdateManager.isInternetAvailable(appContext)) return
        checkForUpdates(silent = true)
    }

    fun startFocusSession(
        label: String,
        durationMinutes: Int,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        dndEnabled: Boolean,
        isCycleMode: Boolean = false,
        cycleRounds: Int = 1,
        breakMinutes: Int = 5
    ) {
        val fallback = if (preferences.value.isPersian) "مطالعه" else "Study"
        val cleanLabel = label.trim().ifBlank { fallback }
        val intent = Intent(appContext, FocusMonitorService::class.java).apply {
            action = FocusMonitorService.ACTION_START_SESSION
            putExtra(FocusMonitorService.EXTRA_LABEL, cleanLabel)
            putExtra(FocusMonitorService.EXTRA_DURATION_MINUTES, durationMinutes)
            putExtra(FocusMonitorService.EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(FocusMonitorService.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
            putExtra(FocusMonitorService.EXTRA_DND_ENABLED, dndEnabled)
            putExtra(FocusMonitorService.EXTRA_CYCLE_MODE, isCycleMode)
            putExtra(FocusMonitorService.EXTRA_CYCLE_ROUNDS, cycleRounds)
            putExtra(FocusMonitorService.EXTRA_BREAK_MINUTES, breakMinutes)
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
        FocusWidgetProvider.refreshAllWidgets(appContext)
    }

    fun clearHistory() {
        repository.clearHistory()
        FocusWidgetProvider.refreshAllWidgets(appContext)
    }

    fun dismissCompletedBanner() {
        repository.clearLastCompletedBanner()
    }

    fun setThemeMode(mode: AppThemeMode) {
        repository.updatePreferences { it.copy(themeMode = mode) }
    }

    fun setPersianLanguage(enabled: Boolean) {
        repository.updatePreferences {
            it.copy(
                isPersian = enabled,
                defaultLabel = if (enabled) "مطالعه" else "Study"
            )
        }
        FocusWidgetProvider.refreshAllWidgets(appContext)
    }

    fun setDailyGoalMinutes(minutes: Int) {
        repository.updatePreferences { it.copy(dailyGoalMinutes = minutes.coerceIn(30, 480)) }
        FocusWidgetProvider.refreshAllWidgets(appContext)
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

    fun setAllowMediaInDnd(enabled: Boolean) {
        repository.updatePreferences { it.copy(allowMediaInDnd = enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        repository.updatePreferences { it.copy(autoCheckUpdates = enabled) }
    }

    fun setAntiImpulseGuard(enabled: Boolean) {
        repository.updatePreferences { it.copy(antiImpulseGuardEnabled = enabled) }
    }

    fun tryUnlockSpecialEdition(rawInput: String): Boolean {
        val normalized = normalizeDigits(rawInput)
            .replace("-", "/")
            .replace(".", "/")
            .replace(" ", "")
            .trim()

        val valid = normalized == "1405/4/26" ||
            normalized == "1405/04/26" ||
            normalized == "14050426"

        if (valid) {
            repository.updatePreferences { it.copy(specialEditionUnlocked = true) }
            _showHeartRain.value = true
        }
        return valid
    }

    fun dismissHeartRain() {
        _showHeartRain.value = false
    }

    fun hideSpecialEdition() {
        repository.updatePreferences { it.copy(specialEditionUnlocked = false) }
    }

    fun setYaldaGiftChoice(choice: Int) {
        val safe = if (choice == 2) 2 else 1
        repository.updatePreferences { it.copy(yaldaGiftChoice = safe) }
    }

    fun markYaldaPopupShown() {
        repository.updatePreferences { it.copy(yaldaPopupShown = true) }
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toggleExtraAllowedPackage(packageName: String) {
        repository.updatePreferences { prefs ->
            val nextSet = prefs.extraAllowedPackages.toMutableSet()
            if (nextSet.contains(packageName)) {
                nextSet.remove(packageName)
            } else {
                nextSet.add(packageName)
            }
            prefs.copy(extraAllowedPackages = nextSet)
        }
        if (activeSession.value.isActive) {
            val refresh = Intent(appContext, FocusMonitorService::class.java).apply {
                action = FocusMonitorService.ACTION_REFRESH_ALLOWED
            }
            appContext.startService(refresh)
        }
    }

    fun resetExtraAllowedPackages() {
        repository.updatePreferences { it.copy(extraAllowedPackages = emptySet()) }
        if (activeSession.value.isActive) {
            val refresh = Intent(appContext, FocusMonitorService::class.java).apply {
                action = FocusMonitorService.ACTION_REFRESH_ALLOWED
            }
            appContext.startService(refresh)
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_updateState.value is UpdateUiState.Checking) {
            return
        }
        if (!silent) {
            _updateState.value = UpdateUiState.Checking
        }
        viewModelScope.launch {
            when (val res = AppUpdateManager.checkForUpdate(appContext)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.value = UpdateUiState.Available(res.currentVersion, res.release)
                }
                is UpdateCheckResult.UpToDate -> {
                    if (!silent) {
                        _updateState.value = UpdateUiState.UpToDate(res.currentVersion)
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (!silent) {
                        _updateState.value = UpdateUiState.Error(res.message)
                    }
                }
            }
        }
    }

    fun downloadAndInstallDirect(release: ReleaseInfo) {
        downloadJob?.cancel()
        _updateState.value = UpdateUiState.Downloading(
            release = release,
            percent = 0,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes
        )
        downloadJob = viewModelScope.launch {
            val result = AppUpdateManager.downloadApkInApp(
                context = appContext,
                release = release
            ) { downloaded, total, percent ->
                _updateState.value = UpdateUiState.Downloading(
                    release = release,
                    percent = percent,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }
            result.onSuccess { downloaded ->
                _updateState.value = UpdateUiState.DownloadCompleted(
                    release = release,
                    fileName = downloaded.fileName
                )
            }.onFailure { err ->
                if (err is CancellationException) {
                    _updateState.value = UpdateUiState.Idle
                } else {
                    _updateState.value = UpdateUiState.Error(err.message ?: "Download failed")
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _updateState.value = UpdateUiState.Idle
    }

    fun openDownloadedApkFolder() {
        AppUpdateManager.openSystemDownloads(appContext)
        _updateState.value = UpdateUiState.Idle
    }

    fun openReleaseDownload(release: ReleaseInfo) {
        AppUpdateManager.openUpdateDownload(appContext, release)
        _updateState.value = UpdateUiState.Idle
    }

    fun dismissUpdateDialog() {
        if (_updateState.value is UpdateUiState.Downloading) return
        _updateState.value = UpdateUiState.Idle
    }

    fun saveBlockRule(rule: AppBlockRule) {
        repository.saveBlockRule(rule)
        syncBlockerService()
    }

    fun setBlockRuleEnabled(ruleId: Long, enabled: Boolean) {
        repository.setBlockRuleEnabled(ruleId, enabled)
        syncBlockerService()
    }

    fun deleteBlockRule(ruleId: Long) {
        repository.deleteBlockRule(ruleId)
        syncBlockerService()
    }

    fun syncBlockerService() {
        val intent = Intent(appContext, FocusMonitorService::class.java).apply {
            action = FocusMonitorService.ACTION_SYNC_BLOCKER
        }
        if (repository.activeSession.value.isActive || repository.hasEnabledBlockRules()) {
            runCatching { ContextCompat.startForegroundService(appContext, intent) }
        } else {
            runCatching { appContext.stopService(intent) }
        }
    }
}
