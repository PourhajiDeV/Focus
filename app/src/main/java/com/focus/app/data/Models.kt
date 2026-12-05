package com.focus.app.data

enum class SessionStatus {
    COMPLETED,
    CANCELLED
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
    val alarmId: Long? = null
)

data class FocusStats(
    val todayMinutes: Long = 0L,
    val totalFocusMinutes: Long = 0L,
    val completedCount: Int = 0,
    val cancelledCount: Int = 0,
    val currentStreakDays: Int = 0,
    val completionRatePercent: Int = 0
)

data class AppPreferences(
    val darkTheme: Boolean = true,
    val isPersian: Boolean = false,
    val defaultDurationMinutes: Int = 25,
    val dailyGoalMinutes: Int = 120,
    val defaultLabel: String = "Deep Focus",
    val defaultSoundEnabled: Boolean = true,
    val defaultVibrateEnabled: Boolean = true,
    val defaultDndEnabled: Boolean = true
)
