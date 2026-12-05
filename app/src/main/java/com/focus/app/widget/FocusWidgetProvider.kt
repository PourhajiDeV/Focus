package com.focus.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.focus.app.FocusApplication
import com.focus.app.R
import com.focus.app.data.SessionPhase
import com.focus.app.service.FocusMonitorService
import com.focus.app.ui.FocusLockActivity
import com.focus.app.ui.MainActivity
import kotlin.math.roundToInt

class FocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_QUICK_START) {
            val minutes = intent.getIntExtra(EXTRA_QUICK_MINUTES, 25)
            val app = context.applicationContext as FocusApplication
            val prefs = app.repository.preferences.value
            val startIntent = Intent(context, FocusMonitorService::class.java).apply {
                action = FocusMonitorService.ACTION_START_SESSION
                putExtra(FocusMonitorService.EXTRA_LABEL, prefs.defaultLabel)
                putExtra(FocusMonitorService.EXTRA_DURATION_MINUTES, minutes)
                putExtra(FocusMonitorService.EXTRA_SOUND_ENABLED, prefs.defaultSoundEnabled)
                putExtra(FocusMonitorService.EXTRA_VIBRATE_ENABLED, prefs.defaultVibrateEnabled)
                putExtra(FocusMonitorService.EXTRA_DND_ENABLED, prefs.defaultDndEnabled)
            }
            ContextCompat.startForegroundService(context, startIntent)
        }
    }

    companion object {
        const val ACTION_WIDGET_QUICK_START = "com.focus.app.WIDGET_QUICK_START"
        private const val EXTRA_QUICK_MINUTES = "extra_quick_minutes"

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FocusWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val app = context.applicationContext as FocusApplication
            val repo = app.repository
            repo.updateActiveRemainingSeconds()

            val prefs = repo.preferences.value
            val stats = repo.stats.value
            val active = repo.activeSession.value
            val isPersian = prefs.isPersian

            val views = RemoteViews(context.packageName, R.layout.widget_focus)

            val openAppIntent = PendingIntent.getActivity(
                context,
                100,
                Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_open_app_btn, openAppIntent)

            val goal = prefs.dailyGoalMinutes.coerceAtLeast(30)
            val pct = ((stats.todayMinutes.toDouble() / goal.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)

            views.setTextViewText(
                R.id.widget_streak_badge,
                if (isPersian) "${stats.currentStreakDays} روز" else "${stats.currentStreakDays}d"
            )
            views.setTextViewText(
                R.id.widget_today_text,
                if (isPersian) {
                    "امروز: ${stats.todayMinutes} از $goal دقیقه"
                } else {
                    "Today: ${stats.todayMinutes} / ${goal}m"
                }
            )
            views.setTextViewText(R.id.widget_goal_percent, "$pct%")
            views.setProgressBar(R.id.widget_goal_progress, 100, pct, false)

            if (active.isActive && active.remainingSeconds > 0L) {
                views.setViewVisibility(R.id.widget_active_row, View.VISIBLE)
                views.setViewVisibility(R.id.widget_idle_row, View.GONE)

                val statusText = if (active.phase == SessionPhase.BREAK) {
                    if (isPersian) "استراحت" else "Break"
                } else {
                    if (isPersian) "قفل فعال" else "Active"
                }
                views.setTextViewText(R.id.widget_status_badge, statusText)

                val activeTitle = if (active.isCycleMode) {
                    "${active.label} (${active.currentRound}/${active.totalRounds})"
                } else {
                    active.label
                }
                views.setTextViewText(R.id.widget_active_label, activeTitle)

                val remainingMs = (active.endAtMillis - System.currentTimeMillis()).coerceAtLeast(1000L)
                views.setChronometer(
                    R.id.widget_chronometer,
                    SystemClock.elapsedRealtime() + remainingMs,
                    null,
                    true
                )
                views.setChronometerCountDown(R.id.widget_chronometer, true)

                val openLockIntent = PendingIntent.getActivity(
                    context,
                    101,
                    Intent(context, FocusLockActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setTextViewText(
                    R.id.widget_open_active_btn,
                    if (isPersian) "مشاهده" else "Open"
                )
                views.setOnClickPendingIntent(R.id.widget_open_active_btn, openLockIntent)
            } else {
                views.setViewVisibility(R.id.widget_active_row, View.GONE)
                views.setViewVisibility(R.id.widget_idle_row, View.VISIBLE)
                views.setChronometer(
                    R.id.widget_chronometer,
                    SystemClock.elapsedRealtime(),
                    null,
                    false
                )

                views.setTextViewText(
                    R.id.widget_status_badge,
                    if (isPersian) "آماده" else "Ready"
                )
                views.setTextViewText(
                    R.id.widget_quick_25,
                    if (isPersian) "شروع 25د" else "Start 25m"
                )
                views.setTextViewText(
                    R.id.widget_quick_50,
                    if (isPersian) "شروع 50د" else "Start 50m"
                )
                views.setTextViewText(
                    R.id.widget_open_app_btn,
                    if (isPersian) "باز کردن" else "Open"
                )

                views.setOnClickPendingIntent(
                    R.id.widget_quick_25,
                    buildQuickStartPendingIntent(context, 25, 201)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_quick_50,
                    buildQuickStartPendingIntent(context, 50, 202)
                )
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun buildQuickStartPendingIntent(
            context: Context,
            minutes: Int,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, FocusWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_QUICK_START
                putExtra(EXTRA_QUICK_MINUTES, minutes)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
