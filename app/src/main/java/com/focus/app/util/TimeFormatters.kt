package com.focus.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeFormatters {

    private val shortDayNamesEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val shortDayNamesFa = listOf("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه", "یکشنبه")
    private val persianMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    fun formatCountdown(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600L
        val minutes = (clamped % 3600L) / 60L
        val seconds = clamped % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatClockTime(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    fun formatMinutesSummary(totalMinutes: Long, isPersian: Boolean = false): String {
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        if (isPersian) {
            return when {
                hours > 0L && mins > 0L -> "${hours} ساعت و ${mins} دقیقه"
                hours > 0L -> "${hours} ساعت"
                else -> "${mins} دقیقه"
            }
        }
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun formatActualDuration(seconds: Long, isPersian: Boolean = false): String {
        val mins = seconds / 60L
        val secs = seconds % 60L
        if (isPersian) {
            return when {
                mins >= 60L -> formatMinutesSummary(mins, true)
                mins > 0L && secs > 0L -> "${mins} دقیقه و ${secs} ثانیه"
                mins > 0L -> "${mins} دقیقه"
                else -> "${secs} ثانیه"
            }
        }
        return when {
            mins >= 60L -> formatMinutesSummary(mins, false)
            mins > 0L && secs > 0L -> "${mins}m ${secs}s"
            mins > 0L -> "${mins} min"
            else -> "${secs} sec"
        }
    }

    fun formatDateTime(millis: Long, isPersian: Boolean = false): String {
        if (isPersian) {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            val (_, jm, jd) = gregorianToJalali(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            val time = formatClockTime(
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            )
            return "$jd ${persianMonths[jm - 1]} - $time"
        }
        val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.US)
        return formatter.format(Date(millis))
    }

    fun formatDateOnly(millis: Long, isPersian: Boolean = false): String {
        if (isPersian) {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            val (jy, jm, jd) = gregorianToJalali(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            return "$jd ${persianMonths[jm - 1]} $jy"
        }
        val formatter = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
        return formatter.format(Date(millis))
    }

    fun formatRepeatMask(mask: Int, isPersian: Boolean = false): String {
        if (isPersian) {
            if (mask == 0) return "فقط یک بار"
            if (mask == 0b1111111) return "هر روز"
            val orderedPersianIndices = listOf(5, 6, 0, 1, 2, 3, 4)
            val active = mutableListOf<String>()
            for (idx in orderedPersianIndices) {
                if ((mask and (1 shl idx)) != 0) {
                    active.add(shortDayNamesFa[idx])
                }
            }
            return active.joinToString("، ")
        }

        if (mask == 0) return "Once"
        if (mask == 0b1111111) return "Every day"
        if (mask == 0b0011111) return "Weekdays"
        if (mask == 0b1100000) return "Weekends"
        val active = mutableListOf<String>()
        for (i in 0 until 7) {
            if ((mask and (1 shl i)) != 0) {
                active.add(shortDayNamesEn[i])
            }
        }
        return active.joinToString(", ")
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }
}
