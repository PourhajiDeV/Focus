package com.focus.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.focus.app.FocusApplication
import com.focus.app.data.SessionStatus
import com.focus.app.service.FocusMonitorService

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val app = context.applicationContext as FocusApplication
        val repo = app.repository

        // Reschedule all enabled focus alarms
        FocusAlarmScheduler.rescheduleAllEnabled(context, repo.getAllAlarms())

        // Resume or close any active focus session if device restarted mid-session
        val active = repo.activeSession.value
        if (active.isActive) {
            if (active.remainingSeconds > 2L) {
                val resumeIntent = Intent(context, FocusMonitorService::class.java).apply {
                    this.action = FocusMonitorService.ACTION_RESUME_SESSION
                }
                ContextCompat.startForegroundService(context, resumeIntent)
            } else {
                repo.finishActiveSession(SessionStatus.COMPLETED)
                if (repo.hasEnabledBlockRules()) {
                    val syncIntent = Intent(context, FocusMonitorService::class.java).apply {
                        this.action = FocusMonitorService.ACTION_SYNC_BLOCKER
                    }
                    ContextCompat.startForegroundService(context, syncIntent)
                }
            }
        } else if (repo.hasEnabledBlockRules()) {
            val syncIntent = Intent(context, FocusMonitorService::class.java).apply {
                this.action = FocusMonitorService.ACTION_SYNC_BLOCKER
            }
            ContextCompat.startForegroundService(context, syncIntent)
        }
    }
}
