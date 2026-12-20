package com.focus.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.os.Build
import com.focus.app.alarm.FocusAlarmScheduler
import com.focus.app.data.FocusRepository

class FocusApplication : Application() {

    lateinit var repository: FocusRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = FocusRepository(this)
        createNotificationChannels()
        FocusAlarmScheduler.rescheduleAllEnabled(this, repository.getAllAlarms())
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Active Focus Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Displays live focus countdown and lock status"
            setShowBadge(false)
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "Focus Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when scheduled focus time starts or completes"
            enableVibration(true)
            setSound(
                null,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
            )
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannel(timerChannel)
        nm.createNotificationChannel(alarmChannel)

        val blockerChannel = NotificationChannel(
            CHANNEL_BLOCKER,
            "Weekly App Blocker",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Keeps scheduled app blocks active outside focus sessions"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(blockerChannel)
    }

    companion object {
        const val CHANNEL_TIMER = "focus_timer_channel"
        const val CHANNEL_ALARM = "focus_alarm_channel"
        const val CHANNEL_BLOCKER = "focus_blocker_channel"
    }
}
