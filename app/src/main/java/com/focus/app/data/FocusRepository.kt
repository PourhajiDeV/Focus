package com.focus.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

class FocusRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = FocusDatabase(appContext)
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _sessions = MutableStateFlow<List<FocusSession>>(emptyList())
    val sessions: StateFlow<List<FocusSession>> = _sessions.asStateFlow()

    private val _alarms = MutableStateFlow<List<FocusAlarm>>(emptyList())
    val alarms: StateFlow<List<FocusAlarm>> = _alarms.asStateFlow()

    private val _stats = MutableStateFlow(FocusStats())
    val stats: StateFlow<FocusStats> = _stats.asStateFlow()

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val _activeSession = MutableStateFlow(loadActiveSession())
    val activeSession: StateFlow<ActiveSessionState> = _activeSession.asStateFlow()

    private val _lastCompletedSession = MutableStateFlow<FocusSession?>(null)
    val lastCompletedSession: StateFlow<FocusSession?> = _lastCompletedSession.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        val loadedSessions = db.getAllSessions()
        _sessions.value = loadedSessions
        _alarms.value = db.getAllAlarms()
        _stats.value = computeStats(loadedSessions)
        _activeSession.value = loadActiveSession()
    }

    fun startActiveSession(
        label: String,
        durationMinutes: Int,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        dndEnabled: Boolean,
        alarmId: Long? = null
    ): ActiveSessionState {
        val now = System.currentTimeMillis()
        val plannedSeconds = durationMinutes.coerceAtLeast(1) * 60L
        val endAt = now + plannedSeconds * 1000L

        prefs.edit()
            .putBoolean(KEY_ACTIVE, true)
            .putString(KEY_ACTIVE_LABEL, label)
            .putLong(KEY_ACTIVE_PLANNED_SEC, plannedSeconds)
            .putLong(KEY_ACTIVE_START, now)
            .putLong(KEY_ACTIVE_END, endAt)
            .putBoolean(KEY_ACTIVE_SOUND, soundEnabled)
            .putBoolean(KEY_ACTIVE_VIBRATE, vibrateEnabled)
            .putBoolean(KEY_ACTIVE_DND, dndEnabled)
            .putLong(KEY_ACTIVE_ALARM_ID, alarmId ?: -1L)
            .apply()

        val state = ActiveSessionState(
            isActive = true,
            label = label,
            plannedDurationSeconds = plannedSeconds,
            remainingSeconds = plannedSeconds,
            startedAtMillis = now,
            endAtMillis = endAt,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled,
            dndEnabled = dndEnabled,
            alarmId = alarmId
        )
        _activeSession.value = state
        return state
    }

    fun updateActiveRemainingSeconds() {
        val current = loadActiveSession()
        _activeSession.value = current
    }

    fun finishActiveSession(
        status: SessionStatus,
        cancelReason: String = ""
    ): FocusSession? {
        val current = loadActiveSession()
        if (!current.isActive) return null

        val now = System.currentTimeMillis()
        val elapsedSeconds = ((now - current.startedAtMillis) / 1000L)
            .coerceIn(1L, current.plannedDurationSeconds)
        val actualSeconds = if (status == SessionStatus.COMPLETED) {
            current.plannedDurationSeconds
        } else {
            elapsedSeconds
        }

        val session = FocusSession(
            label = current.label,
            plannedDurationMinutes = (current.plannedDurationSeconds / 60L).toInt().coerceAtLeast(1),
            actualDurationSeconds = actualSeconds,
            startedAtMillis = current.startedAtMillis,
            endedAtMillis = now,
            status = status,
            cancelReason = cancelReason.trim(),
            alarmId = current.alarmId
        )

        val insertedId = db.insertSession(session)
        val savedSession = session.copy(id = insertedId)

        clearActiveSessionPrefs()
        _activeSession.value = ActiveSessionState()
        _lastCompletedSession.value = savedSession

        val updatedSessions = db.getAllSessions()
        _sessions.value = updatedSessions
        _stats.value = computeStats(updatedSessions)

        return savedSession
    }

    fun clearLastCompletedBanner() {
        _lastCompletedSession.value = null
    }

    private fun clearActiveSessionPrefs() {
        prefs.edit()
            .putBoolean(KEY_ACTIVE, false)
            .remove(KEY_ACTIVE_LABEL)
            .remove(KEY_ACTIVE_PLANNED_SEC)
            .remove(KEY_ACTIVE_START)
            .remove(KEY_ACTIVE_END)
            .remove(KEY_ACTIVE_ALARM_ID)
            .apply()
    }

    fun saveDndSnapshot(previousFilter: Int) {
        prefs.edit()
            .putBoolean(KEY_DND_MODIFIED, true)
            .putInt(KEY_PREV_DND_FILTER, previousFilter)
            .apply()
    }

    fun consumeDndSnapshot(): Int? {
        if (!prefs.getBoolean(KEY_DND_MODIFIED, false)) return null
        val prev = prefs.getInt(KEY_PREV_DND_FILTER, -1)
        prefs.edit()
            .putBoolean(KEY_DND_MODIFIED, false)
            .remove(KEY_PREV_DND_FILTER)
            .apply()
        return if (prev >= 0) prev else null
    }

    fun saveAlarm(alarm: FocusAlarm): FocusAlarm {
        val saved = if (alarm.id == 0L) {
            val id = db.insertAlarm(alarm)
            alarm.copy(id = id)
        } else {
            db.updateAlarm(alarm)
            alarm
        }
        _alarms.value = db.getAllAlarms()
        return saved
    }

    fun deleteAlarm(alarmId: Long) {
        db.deleteAlarm(alarmId)
        _alarms.value = db.getAllAlarms()
    }

    fun getAlarmById(alarmId: Long): FocusAlarm? = db.getAlarmById(alarmId)

    fun getAllAlarms(): List<FocusAlarm> = db.getAllAlarms()

    fun deleteSession(sessionId: Long) {
        db.deleteSession(sessionId)
        val updated = db.getAllSessions()
        _sessions.value = updated
        _stats.value = computeStats(updated)
    }

    fun clearHistory() {
        db.clearSessions()
        _sessions.value = emptyList()
        _stats.value = FocusStats()
    }

    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_preferences.value)
        prefs.edit()
            .putBoolean(KEY_DARK_THEME, next.darkTheme)
            .putBoolean(KEY_IS_PERSIAN, next.isPersian)
            .putInt(KEY_DEFAULT_DURATION, next.defaultDurationMinutes)
            .putInt(KEY_DAILY_GOAL, next.dailyGoalMinutes)
            .putString(KEY_DEFAULT_LABEL, next.defaultLabel)
            .putBoolean(KEY_DEFAULT_SOUND, next.defaultSoundEnabled)
            .putBoolean(KEY_DEFAULT_VIBRATE, next.defaultVibrateEnabled)
            .putBoolean(KEY_DEFAULT_DND, next.defaultDndEnabled)
            .apply()
        _preferences.value = next
    }

    private fun loadPreferences(): AppPreferences {
        val isPersian = prefs.getBoolean(KEY_IS_PERSIAN, false)
        val fallbackLabel = if (isPersian) "تمرکز عمیق" else "Deep Focus"
        return AppPreferences(
            darkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            isPersian = isPersian,
            defaultDurationMinutes = prefs.getInt(KEY_DEFAULT_DURATION, 25),
            dailyGoalMinutes = prefs.getInt(KEY_DAILY_GOAL, 120),
            defaultLabel = prefs.getString(KEY_DEFAULT_LABEL, fallbackLabel) ?: fallbackLabel,
            defaultSoundEnabled = prefs.getBoolean(KEY_DEFAULT_SOUND, true),
            defaultVibrateEnabled = prefs.getBoolean(KEY_DEFAULT_VIBRATE, true),
            defaultDndEnabled = prefs.getBoolean(KEY_DEFAULT_DND, true)
        )
    }

    private fun loadActiveSession(): ActiveSessionState {
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return ActiveSessionState()
        val now = System.currentTimeMillis()
        val endAt = prefs.getLong(KEY_ACTIVE_END, 0L)
        val plannedSec = prefs.getLong(KEY_ACTIVE_PLANNED_SEC, 0L)
        val startAt = prefs.getLong(KEY_ACTIVE_START, 0L)
        val remaining = max(0L, (endAt - now + 999L) / 1000L)
        val rawAlarmId = prefs.getLong(KEY_ACTIVE_ALARM_ID, -1L)

        return ActiveSessionState(
            isActive = true,
            label = prefs.getString(KEY_ACTIVE_LABEL, "Focus Session") ?: "Focus Session",
            plannedDurationSeconds = plannedSec,
            remainingSeconds = remaining,
            startedAtMillis = startAt,
            endAtMillis = endAt,
            soundEnabled = prefs.getBoolean(KEY_ACTIVE_SOUND, true),
            vibrateEnabled = prefs.getBoolean(KEY_ACTIVE_VIBRATE, true),
            dndEnabled = prefs.getBoolean(KEY_ACTIVE_DND, true),
            alarmId = if (rawAlarmId > 0L) rawAlarmId else null
        )
    }

    private fun computeStats(sessions: List<FocusSession>): FocusStats {
        if (sessions.isEmpty()) return FocusStats()

        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        var todaySeconds = 0L
        var totalCompletedSeconds = 0L
        var completedCount = 0
        var cancelledCount = 0
        val completedDayKeys = HashSet<Int>()
        val cal = Calendar.getInstance()

        for (session in sessions) {
            if (session.status == SessionStatus.COMPLETED) {
                completedCount++
                totalCompletedSeconds += session.actualDurationSeconds
                if (session.startedAtMillis >= startOfToday) {
                    todaySeconds += session.actualDurationSeconds
                }
                cal.timeInMillis = session.startedAtMillis
                completedDayKeys.add(cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR))
            } else {
                cancelledCount++
                if (session.startedAtMillis >= startOfToday) {
                    todaySeconds += session.actualDurationSeconds
                }
            }
        }

        val totalSessions = completedCount + cancelledCount
        val rate = if (totalSessions > 0) {
            ((completedCount.toDouble() / totalSessions.toDouble()) * 100.0).roundToInt()
        } else {
            0
        }

        val streak = calculateStreak(completedDayKeys)

        return FocusStats(
            todayMinutes = todaySeconds / 60L,
            totalFocusMinutes = totalCompletedSeconds / 60L,
            completedCount = completedCount,
            cancelledCount = cancelledCount,
            currentStreakDays = streak,
            completionRatePercent = rate
        )
    }

    private fun calculateStreak(dayKeys: Set<Int>): Int {
        if (dayKeys.isEmpty()) return 0
        val cal = Calendar.getInstance()
        val todayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        if (!dayKeys.contains(todayKey)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (true) {
            val key = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
            if (dayKeys.contains(key)) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    companion object {
        private const val PREFS_NAME = "focus_prefs"
        private const val KEY_ACTIVE = "active_is_active"
        private const val KEY_ACTIVE_LABEL = "active_label"
        private const val KEY_ACTIVE_PLANNED_SEC = "active_planned_sec"
        private const val KEY_ACTIVE_START = "active_start"
        private const val KEY_ACTIVE_END = "active_end"
        private const val KEY_ACTIVE_SOUND = "active_sound"
        private const val KEY_ACTIVE_VIBRATE = "active_vibrate"
        private const val KEY_ACTIVE_DND = "active_dnd"
        private const val KEY_ACTIVE_ALARM_ID = "active_alarm_id"

        private const val KEY_DND_MODIFIED = "dnd_modified"
        private const val KEY_PREV_DND_FILTER = "prev_dnd_filter"

        private const val KEY_DARK_THEME = "pref_dark_theme"
        private const val KEY_IS_PERSIAN = "pref_is_persian"
        private const val KEY_DEFAULT_DURATION = "pref_default_duration"
        private const val KEY_DAILY_GOAL = "pref_daily_goal"
        private const val KEY_DEFAULT_LABEL = "pref_default_label"
        private const val KEY_DEFAULT_SOUND = "pref_default_sound"
        private const val KEY_DEFAULT_VIBRATE = "pref_default_vibrate"
        private const val KEY_DEFAULT_DND = "pref_default_dnd"
    }
}
