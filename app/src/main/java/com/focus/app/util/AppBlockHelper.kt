package com.focus.app.util

import com.focus.app.data.AppBlockRule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Evaluates weekly app-blocking schedules (Bit 0 = Monday .. Bit 6 = Sunday, matching FocusAlarm).
 */
object AppBlockHelper {

    const val MASK_FRIDAY_ONLY = 1 shl 4
    const val MASK_WEEKEND_IRAN = (1 shl 3) or (1 shl 4) // Thursday + Friday
    const val MASK_ALWAYS_BLOCKED = 0

    fun todayDayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun dayBitForCalendar(cal: Calendar): Int {
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun isCurrentlyBlocked(rule: AppBlockRule, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!rule.isEnabled) return false
        return !isAllowedAt(rule, nowMillis)
    }

    fun isAllowedAt(rule: AppBlockRule, timeMillis: Long): Boolean {
        if (rule.allowedDaysMask == 0) return false

        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        val currentBit = dayBitForCalendar(cal)
        val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val todayAllowed = (rule.allowedDaysMask and (1 shl currentBit)) != 0
        if (!rule.useTimeWindow) {
            return todayAllowed
        }

        val startMinutes = rule.allowedStartHour * 60 + rule.allowedStartMinute
        val endMinutes = rule.allowedEndHour * 60 + rule.allowedEndMinute

        return if (startMinutes < endMinutes) {
            todayAllowed && currentMinutes in startMinutes until endMinutes
        } else if (startMinutes > endMinutes) {
            // Overnight window (e.g., 22:00 -> 02:00)
            val prevBit = (currentBit + 6) % 7
            val prevAllowed = (rule.allowedDaysMask and (1 shl prevBit)) != 0
            (todayAllowed && currentMinutes >= startMinutes) ||
                (prevAllowed && currentMinutes < endMinutes)
        } else {
            // Same start and end means full day on allowed days
            todayAllowed
        }
    }

    fun getTodayAttempts(rule: AppBlockRule, nowMillis: Long = System.currentTimeMillis()): Int {
        return if (rule.lastBlockedDayKey == todayDayKey(nowMillis)) {
            rule.blockedAttemptsToday
        } else {
            0
        }
    }

    fun formatAllowedDaysSummary(rule: AppBlockRule, isPersian: Boolean): String {
        val base = when {
            rule.allowedDaysMask == 0 ->
                if (isPersian) "همیشه مسدود" else "Blocked every day"
            rule.allowedDaysMask == 0b1111111 ->
                if (isPersian) "همه روزها" else "Every day"
            rule.allowedDaysMask == MASK_FRIDAY_ONLY ->
                if (isPersian) "فقط جمعه‌ها" else "Fridays only"
            rule.allowedDaysMask == MASK_WEEKEND_IRAN ->
                if (isPersian) "پنج‌شنبه و جمعه" else "Thu & Fri"
            else -> {
                val names = if (isPersian) {
                    listOf("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه", "یک‌شنبه")
                } else {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                }
                val selectedOrder = listOf(5, 6, 0, 1, 2, 3, 4) // Sat -> Fri
                val picked = selectedOrder.filter { (rule.allowedDaysMask and (1 shl it)) != 0 }
                    .map { names[it] }
                val joined = picked.joinToString(if (isPersian) "، " else ", ")
                if (isPersian) "آزاد: $joined" else "Allowed: $joined"
            }
        }

        return if (rule.useTimeWindow && rule.allowedDaysMask != 0) {
            val window = String.format(
                Locale.US,
                "%02d:%02d – %02d:%02d",
                rule.allowedStartHour,
                rule.allowedStartMinute,
                rule.allowedEndHour,
                rule.allowedEndMinute
            )
            "$base • $window"
        } else {
            base
        }
    }

    fun getNextUnlockText(
        rule: AppBlockRule,
        isPersian: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (!rule.isEnabled) {
            return if (isPersian) "غیرفعال" else "Paused"
        }
        if (isAllowedAt(rule, nowMillis)) {
            return if (isPersian) "الان آزاده" else "Allowed right now"
        }
        if (rule.allowedDaysMask == 0) {
            return if (isPersian) "به‌صورت کامل مسدوده" else "Blocked all week"
        }

        val dayNamesFa = listOf("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه", "یک‌شنبه")
        val dayNamesEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

        val startTimeStr = String.format(Locale.US, "%02d:%02d", rule.allowedStartHour, rule.allowedStartMinute)

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMinutes = rule.allowedStartHour * 60 + rule.allowedStartMinute

        for (dayOffset in 0..7) {
            val checkCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val bit = dayBitForCalendar(checkCal)
            if ((rule.allowedDaysMask and (1 shl bit)) == 0) continue

            if (dayOffset == 0) {
                if (rule.useTimeWindow && currentMinutes < startMinutes) {
                    return if (isPersian) "امروز ساعت $startTimeStr باز می‌شه" else "Unlocks today at $startTimeStr"
                }
                continue
            }

            val dayLabel = when (dayOffset) {
                1 -> if (isPersian) "فردا" else "tomorrow"
                else -> if (isPersian) dayNamesFa[bit] else dayNamesEn[bit]
            }
            return if (rule.useTimeWindow) {
                if (isPersian) "$dayLabel ساعت $startTimeStr باز می‌شه" else "Unlocks $dayLabel at $startTimeStr"
            } else {
                if (isPersian) "$dayLabel باز می‌شه" else "Unlocks $dayLabel"
            }
        }

        return if (isPersian) "مسدود" else "Blocked"
    }
}
