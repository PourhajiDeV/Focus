package com.focus.app.data

import android.content.Context
import android.content.SharedPreferences
import com.focus.app.util.AppBlockHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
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

    private val _blockRules = MutableStateFlow<List<AppBlockRule>>(emptyList())
    val blockRules: StateFlow<List<AppBlockRule>> = _blockRules.asStateFlow()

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
        _blockRules.value = db.getAllBlockRules()
        _stats.value = computeStats(loadedSessions)
        _activeSession.value = loadActiveSession()
    }

    fun startActiveSession(
        label: String,
        durationMinutes: Int,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        dndEnabled: Boolean,
        alarmId: Long? = null,
        isCycleMode: Boolean = false,
        totalRounds: Int = 1,
        breakMinutes: Int = 5
    ): ActiveSessionState {
        val now = System.currentTimeMillis()
        val rounds = if (isCycleMode) totalRounds.coerceIn(2, 8) else 1
        val safeBreak = breakMinutes.coerceIn(1, 30)
        val roundFocusMinutes = durationMinutes.coerceAtLeast(1)
        val phaseSeconds = roundFocusMinutes * 60L
        val endAt = now + phaseSeconds * 1000L

        prefs.edit()
            .putBoolean(KEY_ACTIVE, true)
            .putString(KEY_ACTIVE_LABEL, label)
            .putLong(KEY_ACTIVE_PLANNED_SEC, phaseSeconds)
            .putLong(KEY_ACTIVE_START, now)
            .putLong(KEY_ACTIVE_PHASE_START, now)
            .putLong(KEY_ACTIVE_END, endAt)
            .putBoolean(KEY_ACTIVE_SOUND, soundEnabled)
            .putBoolean(KEY_ACTIVE_VIBRATE, vibrateEnabled)
            .putBoolean(KEY_ACTIVE_DND, dndEnabled)
            .putLong(KEY_ACTIVE_ALARM_ID, alarmId ?: -1L)
            .putBoolean(KEY_ACTIVE_CYCLE_MODE, isCycleMode)
            .putInt(KEY_ACTIVE_CURRENT_ROUND, 1)
            .putInt(KEY_ACTIVE_TOTAL_ROUNDS, rounds)
            .putInt(KEY_ACTIVE_FOCUS_PER_ROUND, roundFocusMinutes)
            .putInt(KEY_ACTIVE_BREAK_PER_ROUND, safeBreak)
            .putString(KEY_ACTIVE_PHASE, SessionPhase.FOCUS.name)
            .putLong(KEY_ACTIVE_ACCUMULATED_FOCUS_SEC, 0L)
            .apply()

        val state = ActiveSessionState(
            isActive = true,
            label = label,
            plannedDurationSeconds = phaseSeconds,
            remainingSeconds = phaseSeconds,
            startedAtMillis = now,
            endAtMillis = endAt,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled,
            dndEnabled = dndEnabled,
            alarmId = alarmId,
            isCycleMode = isCycleMode,
            currentRound = 1,
            totalRounds = rounds,
            focusMinutesPerRound = roundFocusMinutes,
            breakMinutesPerRound = safeBreak,
            phase = SessionPhase.FOCUS,
            accumulatedFocusSeconds = 0L
        )
        _activeSession.value = state
        return state
    }

    fun startBreakPhase(): ActiveSessionState? {
        val current = loadActiveSession()
        if (!current.isActive || !current.isCycleMode) return null

        val now = System.currentTimeMillis()
        val updatedAccumulated = current.accumulatedFocusSeconds + (current.focusMinutesPerRound * 60L)
        val breakSeconds = current.breakMinutesPerRound * 60L
        val endAt = now + breakSeconds * 1000L

        prefs.edit()
            .putLong(KEY_ACTIVE_PLANNED_SEC, breakSeconds)
            .putLong(KEY_ACTIVE_PHASE_START, now)
            .putLong(KEY_ACTIVE_END, endAt)
            .putString(KEY_ACTIVE_PHASE, SessionPhase.BREAK.name)
            .putLong(KEY_ACTIVE_ACCUMULATED_FOCUS_SEC, updatedAccumulated)
            .apply()

        val state = current.copy(
            plannedDurationSeconds = breakSeconds,
            remainingSeconds = breakSeconds,
            endAtMillis = endAt,
            phase = SessionPhase.BREAK,
            accumulatedFocusSeconds = updatedAccumulated
        )
        _activeSession.value = state
        return state
    }

    fun startNextFocusRound(): ActiveSessionState? {
        val current = loadActiveSession()
        if (!current.isActive || !current.isCycleMode) return null

        val nextRound = current.currentRound + 1
        if (nextRound > current.totalRounds) return null

        val now = System.currentTimeMillis()
        val focusSeconds = current.focusMinutesPerRound * 60L
        val endAt = now + focusSeconds * 1000L

        prefs.edit()
            .putLong(KEY_ACTIVE_PLANNED_SEC, focusSeconds)
            .putLong(KEY_ACTIVE_PHASE_START, now)
            .putLong(KEY_ACTIVE_END, endAt)
            .putInt(KEY_ACTIVE_CURRENT_ROUND, nextRound)
            .putString(KEY_ACTIVE_PHASE, SessionPhase.FOCUS.name)
            .apply()

        val state = current.copy(
            plannedDurationSeconds = focusSeconds,
            remainingSeconds = focusSeconds,
            endAtMillis = endAt,
            currentRound = nextRound,
            phase = SessionPhase.FOCUS
        )
        _activeSession.value = state
        return state
    }

    fun updateActiveRemainingSeconds() {
        _activeSession.value = loadActiveSession()
    }

    fun setActiveDndEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ACTIVE_DND, enabled).apply()
        _activeSession.value = loadActiveSession()
    }

    fun finishActiveSession(
        status: SessionStatus,
        cancelReason: String = ""
    ): FocusSession? {
        val current = loadActiveSession()
        if (!current.isActive) return null

        val now = System.currentTimeMillis()
        val totalPlannedMinutes = if (current.isCycleMode) {
            current.focusMinutesPerRound * current.totalRounds
        } else {
            current.focusMinutesPerRound.coerceAtLeast(1)
        }

        val phaseStart = prefs.getLong(KEY_ACTIVE_PHASE_START, current.startedAtMillis)
        val currentRoundFocusElapsed = if (current.phase == SessionPhase.FOCUS) {
            ((now - phaseStart) / 1000L).coerceIn(0L, current.focusMinutesPerRound * 60L)
        } else {
            0L
        }

        val actualFocusSeconds = if (status == SessionStatus.COMPLETED) {
            if (current.isCycleMode) {
                current.totalRounds * current.focusMinutesPerRound * 60L
            } else {
                current.plannedDurationSeconds
            }
        } else {
            (current.accumulatedFocusSeconds + currentRoundFocusElapsed).coerceAtLeast(1L)
        }

        val session = FocusSession(
            label = current.label,
            plannedDurationMinutes = totalPlannedMinutes,
            actualDurationSeconds = actualFocusSeconds,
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
            .remove(KEY_ACTIVE_PHASE_START)
            .remove(KEY_ACTIVE_END)
            .remove(KEY_ACTIVE_ALARM_ID)
            .remove(KEY_ACTIVE_CYCLE_MODE)
            .remove(KEY_ACTIVE_CURRENT_ROUND)
            .remove(KEY_ACTIVE_TOTAL_ROUNDS)
            .remove(KEY_ACTIVE_FOCUS_PER_ROUND)
            .remove(KEY_ACTIVE_BREAK_PER_ROUND)
            .remove(KEY_ACTIVE_PHASE)
            .remove(KEY_ACTIVE_ACCUMULATED_FOCUS_SEC)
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

    fun saveBlockRule(rule: AppBlockRule): AppBlockRule {
        val id = db.upsertBlockRule(rule)
        val refreshed = db.getAllBlockRules()
        _blockRules.value = refreshed
        return refreshed.firstOrNull { it.id == id } ?: rule.copy(id = id)
    }

    fun setBlockRuleEnabled(ruleId: Long, enabled: Boolean) {
        db.setBlockRuleEnabled(ruleId, enabled)
        _blockRules.value = db.getAllBlockRules()
    }

    fun deleteBlockRule(ruleId: Long) {
        db.deleteBlockRule(ruleId)
        _blockRules.value = db.getAllBlockRules()
    }

    fun recordBlockedAttempt(ruleId: Long) {
        db.recordBlockedAttempt(ruleId, AppBlockHelper.todayDayKey())
        _blockRules.value = db.getAllBlockRules()
    }

    fun getAllBlockRules(): List<AppBlockRule> = db.getAllBlockRules()

    fun hasEnabledBlockRules(): Boolean = _blockRules.value.any { it.isEnabled }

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
            .putString(KEY_THEME_MODE, next.themeMode.id)
            .putBoolean(KEY_IS_PERSIAN, next.isPersian)
            .putInt(KEY_DEFAULT_DURATION, next.defaultDurationMinutes)
            .putInt(KEY_DAILY_GOAL, next.dailyGoalMinutes)
            .putString(KEY_DEFAULT_LABEL, next.defaultLabel)
            .putBoolean(KEY_DEFAULT_SOUND, next.defaultSoundEnabled)
            .putBoolean(KEY_DEFAULT_VIBRATE, next.defaultVibrateEnabled)
            .putBoolean(KEY_DEFAULT_DND, next.defaultDndEnabled)
            .putBoolean(KEY_ALLOW_MEDIA_IN_DND, next.allowMediaInDnd)
            .putBoolean(KEY_AUTO_CHECK_UPDATES, next.autoCheckUpdates)
            .putBoolean(KEY_ANTI_IMPULSE_GUARD, next.antiImpulseGuardEnabled)
            .putBoolean(KEY_SPECIAL_EDITION_UNLOCKED, next.specialEditionUnlocked)
            .putInt(KEY_YALDA_GIFT_CHOICE, next.yaldaGiftChoice)
            .putBoolean(KEY_YALDA_POPUP_SHOWN, next.yaldaPopupShown)
            .putStringSet(KEY_EXTRA_ALLOWED_PACKAGES, next.extraAllowedPackages)
            .apply()
        _preferences.value = next
    }

    fun getLast7DaysPoints(isPersian: Boolean): List<DailyFocusPoint> {
        val allSessions = _sessions.value
        val result = mutableListOf<DailyFocusPoint>()
        val cal = Calendar.getInstance()
        val enFormat = SimpleDateFormat("EEE", Locale.US)

        for (daysAgo in 6 downTo 0) {
            val dayCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = dayCal.timeInMillis
            val end = start + 86_400_000L

            val daySeconds = allSessions
                .filter { it.startedAtMillis in start until end }
                .sumOf { it.actualDurationSeconds }

            val label = if (isPersian) {
                when (dayCal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.SATURDAY -> "ش"
                    Calendar.SUNDAY -> "ی"
                    Calendar.MONDAY -> "د"
                    Calendar.TUESDAY -> "س"
                    Calendar.WEDNESDAY -> "چ"
                    Calendar.THURSDAY -> "پ"
                    Calendar.FRIDAY -> "ج"
                    else -> ""
                }
            } else {
                enFormat.format(dayCal.time)
            }

            result.add(
                DailyFocusPoint(
                    dayLabel = label,
                    minutes = daySeconds / 60L,
                    isToday = daysAgo == 0
                )
            )
        }
        return result
    }

    fun getTopicBreakdown(): List<TopicFocusStat> {
        val allSessions = _sessions.value
        if (allSessions.isEmpty()) return emptyList()
        val byLabel = HashMap<String, Long>()
        var grandSeconds = 0L
        for (s in allSessions) {
            val prev = byLabel[s.label] ?: 0L
            byLabel[s.label] = prev + s.actualDurationSeconds
            grandSeconds += s.actualDurationSeconds
        }
        val totalMinutes = (grandSeconds / 60L).coerceAtLeast(1L)
        return byLabel.entries
            .map { (label, secs) ->
                val mins = secs / 60L
                val pct = ((mins.toDouble() / totalMinutes.toDouble()) * 100.0).roundToInt()
                    .coerceIn(0, 100)
                TopicFocusStat(label = label, minutes = mins, percent = pct)
            }
            .sortedByDescending { it.minutes }
            .take(5)
    }

    private fun loadPreferences(): AppPreferences {
        val isPersian = prefs.getBoolean(KEY_IS_PERSIAN, true)
        val fallbackLabel = if (isPersian) "مطالعه" else "Study"
        val savedModeStr = prefs.getString(KEY_THEME_MODE, null)
        val themeMode = if (savedModeStr != null) {
            AppThemeMode.fromId(savedModeStr)
        } else {
            AppThemeMode.AUTO
        }
        return AppPreferences(
            themeMode = themeMode,
            isPersian = isPersian,
            defaultDurationMinutes = prefs.getInt(KEY_DEFAULT_DURATION, 25),
            dailyGoalMinutes = prefs.getInt(KEY_DAILY_GOAL, 120),
            defaultLabel = prefs.getString(KEY_DEFAULT_LABEL, fallbackLabel) ?: fallbackLabel,
            defaultSoundEnabled = prefs.getBoolean(KEY_DEFAULT_SOUND, true),
            defaultVibrateEnabled = prefs.getBoolean(KEY_DEFAULT_VIBRATE, true),
            defaultDndEnabled = prefs.getBoolean(KEY_DEFAULT_DND, true),
            allowMediaInDnd = prefs.getBoolean(KEY_ALLOW_MEDIA_IN_DND, true),
            autoCheckUpdates = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true),
            antiImpulseGuardEnabled = prefs.getBoolean(KEY_ANTI_IMPULSE_GUARD, true),
            specialEditionUnlocked = prefs.getBoolean(KEY_SPECIAL_EDITION_UNLOCKED, false),
            yaldaGiftChoice = prefs.getInt(KEY_YALDA_GIFT_CHOICE, 0).coerceIn(0, 2),
            yaldaPopupShown = prefs.getBoolean(KEY_YALDA_POPUP_SHOWN, false),
            extraAllowedPackages = prefs.getStringSet(KEY_EXTRA_ALLOWED_PACKAGES, emptySet())
                ?.toSet() ?: emptySet()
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
        val phaseStr = prefs.getString(KEY_ACTIVE_PHASE, SessionPhase.FOCUS.name)
        val phase = runCatching { SessionPhase.valueOf(phaseStr ?: "FOCUS") }
            .getOrDefault(SessionPhase.FOCUS)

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
            alarmId = if (rawAlarmId > 0L) rawAlarmId else null,
            isCycleMode = prefs.getBoolean(KEY_ACTIVE_CYCLE_MODE, false),
            currentRound = prefs.getInt(KEY_ACTIVE_CURRENT_ROUND, 1),
            totalRounds = prefs.getInt(KEY_ACTIVE_TOTAL_ROUNDS, 1),
            focusMinutesPerRound = prefs.getInt(KEY_ACTIVE_FOCUS_PER_ROUND, (plannedSec / 60L).toInt().coerceAtLeast(1)),
            breakMinutesPerRound = prefs.getInt(KEY_ACTIVE_BREAK_PER_ROUND, 5),
            phase = phase,
            accumulatedFocusSeconds = prefs.getLong(KEY_ACTIVE_ACCUMULATED_FOCUS_SEC, 0L)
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

        val startOfWeekWindow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        var todaySeconds = 0L
        var weeklySeconds = 0L
        var totalCompletedSeconds = 0L
        var completedCount = 0
        var cancelledCount = 0
        val completedDayKeys = HashSet<Int>()
        val cal = Calendar.getInstance()

        for (session in sessions) {
            if (session.startedAtMillis >= startOfToday) {
                todaySeconds += session.actualDurationSeconds
            }
            if (session.startedAtMillis >= startOfWeekWindow) {
                weeklySeconds += session.actualDurationSeconds
            }

            if (session.status == SessionStatus.COMPLETED) {
                completedCount++
                totalCompletedSeconds += session.actualDurationSeconds
                cal.timeInMillis = session.startedAtMillis
                completedDayKeys.add(cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR))
            } else {
                cancelledCount++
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
            completionRatePercent = rate,
            weeklyMinutesTotal = weeklySeconds / 60L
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
        private const val KEY_ACTIVE_PHASE_START = "active_phase_start"
        private const val KEY_ACTIVE_END = "active_end"
        private const val KEY_ACTIVE_SOUND = "active_sound"
        private const val KEY_ACTIVE_VIBRATE = "active_vibrate"
        private const val KEY_ACTIVE_DND = "active_dnd"
        private const val KEY_ACTIVE_ALARM_ID = "active_alarm_id"
        private const val KEY_ACTIVE_CYCLE_MODE = "active_cycle_mode"
        private const val KEY_ACTIVE_CURRENT_ROUND = "active_current_round"
        private const val KEY_ACTIVE_TOTAL_ROUNDS = "active_total_rounds"
        private const val KEY_ACTIVE_FOCUS_PER_ROUND = "active_focus_per_round"
        private const val KEY_ACTIVE_BREAK_PER_ROUND = "active_break_per_round"
        private const val KEY_ACTIVE_PHASE = "active_phase"
        private const val KEY_ACTIVE_ACCUMULATED_FOCUS_SEC = "active_accumulated_focus_sec"

        private const val KEY_DND_MODIFIED = "dnd_modified"
        private const val KEY_PREV_DND_FILTER = "prev_dnd_filter"

        private const val KEY_THEME_MODE = "pref_theme_mode"
        private const val KEY_IS_PERSIAN = "pref_is_persian"
        private const val KEY_DEFAULT_DURATION = "pref_default_duration"
        private const val KEY_DAILY_GOAL = "pref_daily_goal"
        private const val KEY_DEFAULT_LABEL = "pref_default_label"
        private const val KEY_DEFAULT_SOUND = "pref_default_sound"
        private const val KEY_DEFAULT_VIBRATE = "pref_default_vibrate"
        private const val KEY_DEFAULT_DND = "pref_default_dnd"
        private const val KEY_ALLOW_MEDIA_IN_DND = "pref_allow_media_in_dnd"
        private const val KEY_AUTO_CHECK_UPDATES = "pref_auto_check_updates"
        private const val KEY_ANTI_IMPULSE_GUARD = "pref_anti_impulse_guard"
        private const val KEY_SPECIAL_EDITION_UNLOCKED = "pref_special_edition_unlocked"
        private const val KEY_YALDA_GIFT_CHOICE = "pref_yalda_gift_choice"
        private const val KEY_YALDA_POPUP_SHOWN = "pref_yalda_popup_shown"
        private const val KEY_EXTRA_ALLOWED_PACKAGES = "pref_extra_allowed_packages"
    }
}
