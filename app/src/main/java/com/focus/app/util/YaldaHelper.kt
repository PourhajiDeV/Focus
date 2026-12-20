package com.focus.app.util

import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale

enum class YaldaPhase {
    COUNTDOWN,
    ACTIVE,
    ENDED
}

/**
 * Exact Iran Standard Time (UTC+03:30) schedule for Yalda night 2026:
 * - Countdown until: 2026-12-21 21:00:00 +03:30 (9:00 PM IRST)
 * - Active Yalda theme until: 2026-12-22 06:00:00 +03:30 (6:00 AM IRST)
 */
object YaldaHelper {

    val YALDA_START_MILLIS: Long = OffsetDateTime.parse("2026-12-21T21:00:00+03:30")
        .toInstant()
        .toEpochMilli()

    val YALDA_END_MILLIS: Long = OffsetDateTime.parse("2026-12-22T06:00:00+03:30")
        .toInstant()
        .toEpochMilli()

    fun currentPhase(nowMillis: Long = System.currentTimeMillis()): YaldaPhase {
        return when {
            nowMillis < YALDA_START_MILLIS -> YaldaPhase.COUNTDOWN
            nowMillis < YALDA_END_MILLIS -> YaldaPhase.ACTIVE
            else -> YaldaPhase.ENDED
        }
    }

    fun millisUntilStart(nowMillis: Long = System.currentTimeMillis()): Long {
        return (YALDA_START_MILLIS - nowMillis).coerceAtLeast(0L)
    }

    fun millisUntilEnd(nowMillis: Long = System.currentTimeMillis()): Long {
        return (YALDA_END_MILLIS - nowMillis).coerceAtLeast(0L)
    }

    fun formatCountdown(nowMillis: Long = System.currentTimeMillis(), isPersian: Boolean): String {
        val totalSeconds = (millisUntilStart(nowMillis) / 1000L).coerceAtLeast(0L)
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L

        val hms = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        return if (days > 0L) {
            if (isPersian) "$days روز و $hms" else "${days}d $hms"
        } else {
            hms
        }
    }

    fun formatAudioTime(millis: Int): String {
        val totalSec = (millis / 1000).coerceAtLeast(0)
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format(Locale.US, "%02d:%02d", min, sec)
    }

    fun hasReachedYaldaStart(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return Instant.ofEpochMilli(nowMillis).toEpochMilli() >= YALDA_START_MILLIS
    }
}
