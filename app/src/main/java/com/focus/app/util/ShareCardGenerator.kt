package com.focus.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.focus.app.data.FocusSession
import com.focus.app.data.FocusStats
import com.focus.app.data.SessionStatus
import java.io.File
import java.io.FileOutputStream

object ShareCardGenerator {

    fun shareSession(
        context: Context,
        session: FocusSession,
        stats: FocusStats,
        isPersian: Boolean = true
    ) {
        val statusText = if (isPersian) {
            if (session.status == SessionStatus.COMPLETED) "تمرکز تکمیل شد" else "پایان زودهنگام"
        } else {
            if (session.status == SessionStatus.COMPLETED) "FOCUS COMPLETED" else "FOCUS ENDED EARLY"
        }

        val durationText = TimeFormatters.formatActualDuration(session.actualDurationSeconds, isPersian)
        val plainText = if (isPersian) {
            buildString {
                append("گزارش تمرکز (Focus - اختصاصی هانیه)\n")
                append("عنوان: ${session.label}\n")
                append("وضعیت: $statusText\n")
                append("مدت: $durationText\n")
                append("مجموع امروز: ${TimeFormatters.formatMinutesSummary(stats.todayMinutes, true)}\n")
                append("توالی روزانه: ${stats.currentStreakDays} روز")
            }
        } else {
            buildString {
                append("Focus Update (Exclusive for Hanieh)\n")
                append("Task: ${session.label}\n")
                append("Status: $statusText\n")
                append("Duration: $durationText\n")
                append("Today Total: ${TimeFormatters.formatMinutesSummary(stats.todayMinutes, false)}\n")
                append("Streak: ${stats.currentStreakDays} day(s)")
            }
        }

        val subMetric = if (isPersian) {
            "برنامه‌ریزی ${session.plannedDurationMinutes} دقیقه  |  ${TimeFormatters.formatDateTime(session.startedAtMillis, true)}"
        } else {
            "Planned ${session.plannedDurationMinutes} min  |  ${TimeFormatters.formatDateTime(session.startedAtMillis, false)}"
        }

        val bitmap = renderCardBitmap(
            headline = statusText,
            title = session.label,
            bigMetric = durationText,
            subMetric = subMetric,
            stats = stats,
            isCompleted = session.status == SessionStatus.COMPLETED,
            isPersian = isPersian
        )

        launchShareIntent(context, bitmap, plainText, "focus_session_${session.id}.png", isPersian)
    }

    fun shareSummary(
        context: Context,
        stats: FocusStats,
        isPersian: Boolean = true
    ) {
        val todayText = TimeFormatters.formatMinutesSummary(stats.todayMinutes, isPersian)
        val plainText = if (isPersian) {
            buildString {
                append("خلاصه تمرکز روزانه (Focus - اختصاصی هانیه)\n")
                append("امروز: $todayText\n")
                append("کل تمرکز: ${TimeFormatters.formatMinutesSummary(stats.totalFocusMinutes, true)}\n")
                append("جلسات تکمیل‌شده: ${stats.completedCount}\n")
                append("توالی: ${stats.currentStreakDays} روز")
            }
        } else {
            buildString {
                append("Focus Summary (Exclusive for Hanieh)\n")
                append("Today: $todayText\n")
                append("Total Focus: ${TimeFormatters.formatMinutesSummary(stats.totalFocusMinutes, false)}\n")
                append("Completed Sessions: ${stats.completedCount}\n")
                append("Streak: ${stats.currentStreakDays} day(s)")
            }
        }

        val bitmap = renderCardBitmap(
            headline = if (isPersian) "خلاصه تمرکز روزانه" else "DAILY FOCUS SUMMARY",
            title = if (isPersian) "ادامه بده هانیه" else "Stay Intentional",
            bigMetric = todayText,
            subMetric = if (isPersian) {
                "تمرکز امروز  |  ${TimeFormatters.formatDateOnly(System.currentTimeMillis(), true)}"
            } else {
                "Focused Today  |  ${TimeFormatters.formatDateOnly(System.currentTimeMillis(), false)}"
            },
            stats = stats,
            isCompleted = true,
            isPersian = isPersian
        )

        launchShareIntent(context, bitmap, plainText, "focus_summary.png", isPersian)
    }

    private fun launchShareIntent(
        context: Context,
        bitmap: Bitmap,
        plainText: String,
        fileName: String,
        isPersian: Boolean
    ) {
        val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val imageFile = File(sharedDir, fileName)
        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, plainText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserTitle = if (isPersian) "اشتراک‌گذاری پیشرفت تمرکز" else "Share Focus Progress"
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderCardBitmap(
        headline: String,
        title: String,
        bigMetric: String,
        subMetric: String,
        stats: FocusStats,
        isCompleted: Boolean,
        isPersian: Boolean
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep turquoise background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#041215"),
                    Color.parseColor("#0B2A30"),
                    Color.parseColor("#06181C")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Decorative glowing turquoise rings
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#242DD4BF")
        }
        canvas.drawCircle(width * 0.85f, height * 0.16f, 260f, glowPaint)
        canvas.drawCircle(width * 0.85f, height * 0.16f, 180f, glowPaint)
        canvas.drawCircle(width * 0.15f, height * 0.84f, 220f, glowPaint)

        // Outer glass card
        val cardRect = RectF(72f, 96f, width - 72f, height - 96f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CC0D2328")
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#552DD4BF")
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardBorderPaint)

        // Vector emblem at top-left
        val iconCx = 176f
        val iconCy = 204f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#2DD4BF")
        }
        canvas.drawArc(
            RectF(iconCx - 38f, iconCy - 38f, iconCx + 38f, iconCy + 38f),
            -60f,
            300f,
            false,
            ringPaint
        )
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
        }
        canvas.drawCircle(iconCx, iconCy, 12f, dotPaint)

        // Brand name
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.18f
        }
        canvas.drawText("FOCUS", 244f, 219f, brandPaint)

        // Dedication vector heart + label at top-right
        drawVectorHeart(canvas, 916f, 204f, 18f, Color.parseColor("#FB7185"))
        val dedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A5F3FC")
            textSize = 26f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dedicationText = if (isPersian) "اختصاصی هانیه" else "For Hanieh"
        canvas.drawText(dedicationText, 884f, 214f, dedPaint)

        // Status pill
        val accentHex = if (isCompleted) "#14E0D4" else "#F59E0B"
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isCompleted) Color.parseColor("#2614E0D4") else Color.parseColor("#26F59E0B")
        }
        val pillRect = RectF(132f, 300f, 560f, 376f)
        canvas.drawRoundRect(pillRect, 38f, 38f, pillBg)

        // Vector check or pause mark inside pill
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.parseColor(accentHex)
        }
        if (isCompleted) {
            val checkPath = Path().apply {
                moveTo(168f, 338f)
                lineTo(182f, 352f)
                lineTo(206f, 326f)
            }
            canvas.drawPath(checkPath, markPaint)
        } else {
            canvas.drawCircle(186f, 338f, 16f, markPaint)
        }

        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(accentHex)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(headline, 224f, 349f, pillTextPaint)

        // Session Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A5F3FC")
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val trimmedTitle = if (title.length > 26) title.take(24) + "..." else title
        canvas.drawText(trimmedTitle, 132f, 478f, titlePaint)

        // Center Hero Metric Circle
        val heroCx = width / 2f
        val heroCy = 700f
        val heroTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f
            color = Color.parseColor("#164E58")
        }
        canvas.drawCircle(heroCx, heroCy, 178f, heroTrack)

        val heroArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor(accentHex)
        }
        canvas.drawArc(
            RectF(heroCx - 178f, heroCy - 178f, heroCx + 178f, heroCy + 178f),
            -90f,
            if (isCompleted) 360f else 220f,
            false,
            heroArc
        )

        val bigMetricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
            textSize = if (bigMetric.length > 10) 48f else 74f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(bigMetric, heroCx, heroCy + 22f, bigMetricPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8FBEC2")
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subMetric, heroCx, 945f, subPaint)

        // Bottom 3-column stats bar
        val statsBox = RectF(128f, 1020f, width - 128f, 1188f)
        val statsBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#113038")
        }
        canvas.drawRoundRect(statsBox, 32f, 32f, statsBg)

        val colW = statsBox.width() / 3f
        drawStatColumn(
            canvas,
            statsBox.left + colW * 0.5f,
            statsBox.top,
            TimeFormatters.formatMinutesSummary(stats.todayMinutes, isPersian),
            if (isPersian) "امروز" else "TODAY"
        )
        drawStatColumn(
            canvas,
            statsBox.left + colW * 1.5f,
            statsBox.top,
            "${stats.completedCount}",
            if (isPersian) "تکمیل‌شده" else "COMPLETED"
        )
        drawStatColumn(
            canvas,
            statsBox.left + colW * 2.5f,
            statsBox.top,
            if (isPersian) "${stats.currentStreakDays} روز" else "${stats.currentStreakDays}d",
            if (isPersian) "توالی" else "STREAK"
        )

        return bitmap
    }

    private fun drawVectorHeart(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        color: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            moveTo(cx, cy + size * 0.85f)
            cubicTo(
                cx - size * 1.3f, cy + size * 0.05f,
                cx - size * 0.85f, cy - size * 1.05f,
                cx, cy - size * 0.35f
            )
            cubicTo(
                cx + size * 0.85f, cy - size * 1.05f,
                cx + size * 1.3f, cy + size * 0.05f,
                cx, cy + size * 0.85f
            )
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawStatColumn(
        canvas: Canvas,
        centerX: Float,
        topY: Float,
        value: String,
        label: String
    ) {
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2DD4BF")
            textSize = if (value.length > 8) 32f else 40f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8FBEC2")
            textSize = 23f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(value, centerX, topY + 76f, valPaint)
        canvas.drawText(label, centerX, topY + 124f, lblPaint)
    }
}
