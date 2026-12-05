package com.focus.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class FocusDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_SESSIONS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_LABEL TEXT NOT NULL,
                $COL_PLANNED_MINUTES INTEGER NOT NULL,
                $COL_ACTUAL_SECONDS INTEGER NOT NULL,
                $COL_STARTED_AT INTEGER NOT NULL,
                $COL_ENDED_AT INTEGER NOT NULL,
                $COL_STATUS TEXT NOT NULL,
                $COL_CANCEL_REASON TEXT NOT NULL DEFAULT '',
                $COL_ALARM_ID INTEGER
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_ALARMS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_LABEL TEXT NOT NULL,
                $COL_HOUR INTEGER NOT NULL,
                $COL_MINUTE INTEGER NOT NULL,
                $COL_REPEAT_MASK INTEGER NOT NULL DEFAULT 0,
                $COL_DURATION_MINUTES INTEGER NOT NULL,
                $COL_IS_ENABLED INTEGER NOT NULL DEFAULT 1,
                $COL_SOUND_ENABLED INTEGER NOT NULL DEFAULT 1,
                $COL_VIBRATE_ENABLED INTEGER NOT NULL DEFAULT 1,
                $COL_DND_ENABLED INTEGER NOT NULL DEFAULT 1,
                $COL_CYCLE_ENABLED INTEGER NOT NULL DEFAULT 0,
                $COL_CYCLE_ROUNDS INTEGER NOT NULL DEFAULT 4,
                $COL_BREAK_MINUTES INTEGER NOT NULL DEFAULT 5,
                $COL_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_ALARMS ADD COLUMN $COL_CYCLE_ENABLED INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE $TABLE_ALARMS ADD COLUMN $COL_CYCLE_ROUNDS INTEGER NOT NULL DEFAULT 4")
            db.execSQL("ALTER TABLE $TABLE_ALARMS ADD COLUMN $COL_BREAK_MINUTES INTEGER NOT NULL DEFAULT 5")
        }
    }

    @Synchronized
    fun insertSession(session: FocusSession): Long {
        val values = ContentValues().apply {
            put(COL_LABEL, session.label)
            put(COL_PLANNED_MINUTES, session.plannedDurationMinutes)
            put(COL_ACTUAL_SECONDS, session.actualDurationSeconds)
            put(COL_STARTED_AT, session.startedAtMillis)
            put(COL_ENDED_AT, session.endedAtMillis)
            put(COL_STATUS, session.status.name)
            put(COL_CANCEL_REASON, session.cancelReason)
            if (session.alarmId != null) {
                put(COL_ALARM_ID, session.alarmId)
            } else {
                putNull(COL_ALARM_ID)
            }
        }
        return writableDatabase.insert(TABLE_SESSIONS, null, values)
    }

    @Synchronized
    fun getAllSessions(): List<FocusSession> {
        val list = mutableListOf<FocusSession>()
        val cursor = readableDatabase.query(
            TABLE_SESSIONS,
            null,
            null,
            null,
            null,
            null,
            "$COL_STARTED_AT DESC"
        )
        cursor.use { c ->
            val idIdx = c.getColumnIndexOrThrow(COL_ID)
            val labelIdx = c.getColumnIndexOrThrow(COL_LABEL)
            val plannedIdx = c.getColumnIndexOrThrow(COL_PLANNED_MINUTES)
            val actualIdx = c.getColumnIndexOrThrow(COL_ACTUAL_SECONDS)
            val startIdx = c.getColumnIndexOrThrow(COL_STARTED_AT)
            val endIdx = c.getColumnIndexOrThrow(COL_ENDED_AT)
            val statusIdx = c.getColumnIndexOrThrow(COL_STATUS)
            val reasonIdx = c.getColumnIndexOrThrow(COL_CANCEL_REASON)
            val alarmIdIdx = c.getColumnIndexOrThrow(COL_ALARM_ID)

            while (c.moveToNext()) {
                val statusStr = c.getString(statusIdx)
                val status = runCatching { SessionStatus.valueOf(statusStr) }
                    .getOrDefault(SessionStatus.CANCELLED)
                val alarmId = if (c.isNull(alarmIdIdx)) null else c.getLong(alarmIdIdx)
                list.add(
                    FocusSession(
                        id = c.getLong(idIdx),
                        label = c.getString(labelIdx),
                        plannedDurationMinutes = c.getInt(plannedIdx),
                        actualDurationSeconds = c.getLong(actualIdx),
                        startedAtMillis = c.getLong(startIdx),
                        endedAtMillis = c.getLong(endIdx),
                        status = status,
                        cancelReason = c.getString(reasonIdx),
                        alarmId = alarmId
                    )
                )
            }
        }
        return list
    }

    @Synchronized
    fun deleteSession(sessionId: Long) {
        writableDatabase.delete(TABLE_SESSIONS, "$COL_ID = ?", arrayOf(sessionId.toString()))
    }

    @Synchronized
    fun clearSessions() {
        writableDatabase.delete(TABLE_SESSIONS, null, null)
    }

    @Synchronized
    fun insertAlarm(alarm: FocusAlarm): Long {
        val values = alarmToValues(alarm)
        return writableDatabase.insert(TABLE_ALARMS, null, values)
    }

    @Synchronized
    fun updateAlarm(alarm: FocusAlarm) {
        val values = alarmToValues(alarm)
        writableDatabase.update(
            TABLE_ALARMS,
            values,
            "$COL_ID = ?",
            arrayOf(alarm.id.toString())
        )
    }

    @Synchronized
    fun deleteAlarm(alarmId: Long) {
        writableDatabase.delete(TABLE_ALARMS, "$COL_ID = ?", arrayOf(alarmId.toString()))
    }

    @Synchronized
    fun getAlarmById(alarmId: Long): FocusAlarm? {
        val cursor = readableDatabase.query(
            TABLE_ALARMS,
            null,
            "$COL_ID = ?",
            arrayOf(alarmId.toString()),
            null,
            null,
            null
        )
        cursor.use { c ->
            if (c.moveToFirst()) {
                return cursorToAlarm(c)
            }
        }
        return null
    }

    @Synchronized
    fun getAllAlarms(): List<FocusAlarm> {
        val list = mutableListOf<FocusAlarm>()
        val cursor = readableDatabase.query(
            TABLE_ALARMS,
            null,
            null,
            null,
            null,
            null,
            "$COL_HOUR ASC, $COL_MINUTE ASC"
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(cursorToAlarm(c))
            }
        }
        return list
    }

    private fun alarmToValues(alarm: FocusAlarm): ContentValues {
        return ContentValues().apply {
            put(COL_LABEL, alarm.label)
            put(COL_HOUR, alarm.hour)
            put(COL_MINUTE, alarm.minute)
            put(COL_REPEAT_MASK, alarm.repeatDaysMask)
            put(COL_DURATION_MINUTES, alarm.durationMinutes)
            put(COL_IS_ENABLED, if (alarm.isEnabled) 1 else 0)
            put(COL_SOUND_ENABLED, if (alarm.soundEnabled) 1 else 0)
            put(COL_VIBRATE_ENABLED, if (alarm.vibrateEnabled) 1 else 0)
            put(COL_DND_ENABLED, if (alarm.dndEnabled) 1 else 0)
            put(COL_CYCLE_ENABLED, if (alarm.cycleEnabled) 1 else 0)
            put(COL_CYCLE_ROUNDS, alarm.cycleRounds)
            put(COL_BREAK_MINUTES, alarm.breakMinutes)
            put(COL_CREATED_AT, alarm.createdAtMillis)
        }
    }

    private fun cursorToAlarm(c: android.database.Cursor): FocusAlarm {
        return FocusAlarm(
            id = c.getLong(c.getColumnIndexOrThrow(COL_ID)),
            label = c.getString(c.getColumnIndexOrThrow(COL_LABEL)),
            hour = c.getInt(c.getColumnIndexOrThrow(COL_HOUR)),
            minute = c.getInt(c.getColumnIndexOrThrow(COL_MINUTE)),
            repeatDaysMask = c.getInt(c.getColumnIndexOrThrow(COL_REPEAT_MASK)),
            durationMinutes = c.getInt(c.getColumnIndexOrThrow(COL_DURATION_MINUTES)),
            isEnabled = c.getInt(c.getColumnIndexOrThrow(COL_IS_ENABLED)) == 1,
            soundEnabled = c.getInt(c.getColumnIndexOrThrow(COL_SOUND_ENABLED)) == 1,
            vibrateEnabled = c.getInt(c.getColumnIndexOrThrow(COL_VIBRATE_ENABLED)) == 1,
            dndEnabled = c.getInt(c.getColumnIndexOrThrow(COL_DND_ENABLED)) == 1,
            cycleEnabled = c.getInt(c.getColumnIndexOrThrow(COL_CYCLE_ENABLED)) == 1,
            cycleRounds = c.getInt(c.getColumnIndexOrThrow(COL_CYCLE_ROUNDS)),
            breakMinutes = c.getInt(c.getColumnIndexOrThrow(COL_BREAK_MINUTES)),
            createdAtMillis = c.getLong(c.getColumnIndexOrThrow(COL_CREATED_AT))
        )
    }

    companion object {
        private const val DATABASE_NAME = "focus_local.db"
        private const val DATABASE_VERSION = 2

        private const val TABLE_SESSIONS = "focus_sessions"
        private const val TABLE_ALARMS = "focus_alarms"

        private const val COL_ID = "id"
        private const val COL_LABEL = "label"
        private const val COL_PLANNED_MINUTES = "planned_minutes"
        private const val COL_ACTUAL_SECONDS = "actual_seconds"
        private const val COL_STARTED_AT = "started_at"
        private const val COL_ENDED_AT = "ended_at"
        private const val COL_STATUS = "status"
        private const val COL_CANCEL_REASON = "cancel_reason"
        private const val COL_ALARM_ID = "alarm_id"

        private const val COL_HOUR = "hour"
        private const val COL_MINUTE = "minute"
        private const val COL_REPEAT_MASK = "repeat_mask"
        private const val COL_DURATION_MINUTES = "duration_minutes"
        private const val COL_IS_ENABLED = "is_enabled"
        private const val COL_SOUND_ENABLED = "sound_enabled"
        private const val COL_VIBRATE_ENABLED = "vibrate_enabled"
        private const val COL_DND_ENABLED = "dnd_enabled"
        private const val COL_CYCLE_ENABLED = "cycle_enabled"
        private const val COL_CYCLE_ROUNDS = "cycle_rounds"
        private const val COL_BREAK_MINUTES = "break_minutes"
        private const val COL_CREATED_AT = "created_at"
    }
}
