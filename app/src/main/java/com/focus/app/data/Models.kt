package com.focus.app.data

enum class SessionStatus {
    COMPLETED,
    CANCELLED
}

enum class SessionPhase {
    FOCUS,
    BREAK
}

enum class AppThemeMode(val id: String) {
    AUTO("auto"),
    DAWN("dawn"),           // سپیده دم (04:00 - 05:59)
    SUNRISE("sunrise"),     // طلوع (06:00 - 07:59)
    MORNING("morning"),     // صبح (08:00 - 11:59)
    NOON("noon"),           // ظهر (12:00 - 14:59)
    AFTERNOON("afternoon"), // عصر (15:00 - 17:29)
    SUNSET("sunset"),       // غروب (17:30 - 18:59)
    TWILIGHT("twilight"),   // گرگ و میش (19:00 - 20:29)
    NIGHT("night"),         // شب (20:30 - 23:59)
    MIDNIGHT("midnight");   // نیمه‌شب (00:00 - 03:59)

    companion object {
        fun fromId(id: String?): AppThemeMode {
            return entries.firstOrNull { it.id == id } ?: AUTO
        }
    }
}

data class FocusSession(
    val id: Long = 0L,
    val label: String,
    val plannedDurationMinutes: Int,
    val actualDurationSeconds: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val status: SessionStatus,
    val cancelReason: String = "",
    val alarmId: Long? = null
)

data class FocusAlarm(
    val id: Long = 0L,
    val label: String,
    val hour: Int,
    val minute: Int,
    val repeatDaysMask: Int = 0, // Bit 0 = Monday .. Bit 6 = Sunday; 0 = One-time
    val durationMinutes: Int = 25,
    val isEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val dndEnabled: Boolean = true,
    val cycleEnabled: Boolean = false,
    val cycleRounds: Int = 4,
    val breakMinutes: Int = 5,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ActiveSessionState(
    val isActive: Boolean = false,
    val label: String = "Focus Session",
    val plannedDurationSeconds: Long = 0L,
    val remainingSeconds: Long = 0L,
    val startedAtMillis: Long = 0L,
    val endAtMillis: Long = 0L,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val dndEnabled: Boolean = true,
    val alarmId: Long? = null,
    val isCycleMode: Boolean = false,
    val currentRound: Int = 1,
    val totalRounds: Int = 1,
    val focusMinutesPerRound: Int = 25,
    val breakMinutesPerRound: Int = 5,
    val phase: SessionPhase = SessionPhase.FOCUS,
    val accumulatedFocusSeconds: Long = 0L
)

data class DailyFocusPoint(
    val dayLabel: String,
    val minutes: Long,
    val isToday: Boolean
)

data class TopicFocusStat(
    val label: String,
    val minutes: Long,
    val percent: Int
)

data class FocusStats(
    val todayMinutes: Long = 0L,
    val totalFocusMinutes: Long = 0L,
    val completedCount: Int = 0,
    val cancelledCount: Int = 0,
    val currentStreakDays: Int = 0,
    val completionRatePercent: Int = 0,
    val weeklyMinutesTotal: Long = 0L
)

data class AppBlockRule(
    val id: Long = 0L,
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean = true,
    val allowedDaysMask: Int = 0, // Bit 0 = Monday .. Bit 6 = Sunday; 0 = blocked every day
    val useTimeWindow: Boolean = false,
    val allowedStartHour: Int = 14,
    val allowedStartMinute: Int = 0,
    val allowedEndHour: Int = 20,
    val allowedEndMinute: Int = 0,
    val strictMode: Boolean = false,
    val blockedAttemptsTotal: Int = 0,
    val blockedAttemptsToday: Int = 0,
    val lastBlockedDayKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.AUTO,
    val isPersian: Boolean = true,
    val defaultDurationMinutes: Int = 25,
    val dailyGoalMinutes: Int = 120,
    val defaultLabel: String = "مطالعه",
    val defaultSoundEnabled: Boolean = true,
    val defaultVibrateEnabled: Boolean = true,
    val defaultDndEnabled: Boolean = true,
    val allowMediaInDnd: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val antiImpulseGuardEnabled: Boolean = true,
    val specialEditionUnlocked: Boolean = false,
    val yaldaGiftChoice: Int = 1,
    val yaldaPopupShown: Boolean = false,
    val extraAllowedPackages: Set<String> = emptySet()
)
