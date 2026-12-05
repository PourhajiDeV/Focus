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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.focus.app.R
import com.focus.app.data.DailyFocusPoint
import com.focus.app.data.FocusSession
import com.focus.app.data.FocusStats
import com.focus.app.data.SessionStatus
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object ShareCardGenerator {

    fun shareSession(
        context: Context,
        session: FocusSession,
        stats: FocusStats,
        isPersian: Boolean = false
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
            context = context,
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
        isPersian: Boolean = false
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
            context = context,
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

    fun shareWeeklySummary(
        context: Context,
        stats: FocusStats,
        weeklyPoints: List<DailyFocusPoint>,
        isPersian: Boolean = false
    ) {
        val weeklyText = TimeFormatters.formatMinutesSummary(stats.weeklyMinutesTotal, isPersian)
        val plainText = if (isPersian) {
            buildString {
                append("گزارش هفتگی تمرکز (Focus - اختصاصی هانیه)\n")
                append("مجموع ۷ روز اخیر: $weeklyText\n")
                append("تکمیل‌شده: ${stats.completedCount}\n")
                append("توالی: ${stats.currentStreakDays} روز")
            }
        } else {
            buildString {
                append("Weekly Focus Report (Exclusive for Hanieh)\n")
                append("Last 7 Days: $weeklyText\n")
                append("Completed: ${stats.completedCount}\n")
                append("Streak: ${stats.currentStreakDays} day(s)")
            }
        }

        val bitmap = renderWeeklyBitmap(
            context = context,
            stats = stats,
            weeklyPoints = weeklyPoints,
            weeklyText = weeklyText,
            isPersian = isPersian
        )
        launchShareIntent(context, bitmap, plainText, "focus_weekly.png", isPersian)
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
        context: Context,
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

        val regularTypeface = if (isPersian) {
            ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldTypeface = if (isPersian) {
            ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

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
        val innerLeft = cardRect.left + 60f
        val innerRight = cardRect.right - 60f
        val innerWidth = innerRight - innerLeft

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
        val iconCx = innerLeft + 44f
        val iconCy = 204f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#2DD4BF")
        }
        canvas.drawArc(
            RectF(iconCx - 36f, iconCy - 36f, iconCx + 36f, iconCy + 36f),
            -60f,
            300f,
            false,
            ringPaint
        )
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
        }
        canvas.drawCircle(iconCx, iconCy, 11f, dotPaint)

        // Brand name
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.16f
        }
        canvas.drawText("FOCUS", iconCx + 66f, 218f, brandPaint)

        // Dedication vector heart + label at top-right
        val heartCx = innerRight - 20f
        drawVectorHeart(canvas, heartCx, 204f, 17f, Color.parseColor("#FB7185"))
        val dedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A5F3FC")
            textSize = 27f
            textAlign = Paint.Align.RIGHT
            typeface = boldTypeface
        }
        val dedicationText = if (isPersian) "اختصاصی هانیه" else "For Hanieh"
        canvas.drawText(dedicationText, heartCx - 34f, 213f, dedPaint)

        // Dynamic Status Pill (auto-sized to text so text NEVER overflows!)
        val accentHex = if (isCompleted) "#14E0D4" else "#F59E0B"
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(accentHex)
            textSize = 27f
            typeface = boldTypeface
            if (!isPersian) letterSpacing = 0.06f
        }
        val iconBlockWidth = 46f
        val pillHorizontalPad = 34f
        val maxTextWidth = innerWidth - iconBlockWidth - (pillHorizontalPad * 2f)
        while (pillTextPaint.measureText(headline) > maxTextWidth && pillTextPaint.textSize > 18f) {
            pillTextPaint.textSize -= 1f
        }
        val measuredHeadlineWidth = pillTextPaint.measureText(headline)
        val pillWidth = min(
            innerWidth,
            pillHorizontalPad + iconBlockWidth + measuredHeadlineWidth + pillHorizontalPad
        )
        val pillLeft = if (isPersian) innerRight - pillWidth else innerLeft
        val pillRight = pillLeft + pillWidth
        val pillTop = 296f
        val pillBottom = 372f
        val pillCenterY = (pillTop + pillBottom) / 2f

        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isCompleted) Color.parseColor("#2614E0D4") else Color.parseColor("#26F59E0B")
        }
        canvas.drawRoundRect(RectF(pillLeft, pillTop, pillRight, pillBottom), 38f, 38f, pillBg)

        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor(accentHex).let { c ->
                Color.argb(90, Color.red(c), Color.green(c), Color.blue(c))
            }
        }
        canvas.drawRoundRect(RectF(pillLeft, pillTop, pillRight, pillBottom), 38f, 38f, pillBorder)

        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.parseColor(accentHex)
        }

        val iconCenterX = if (isPersian) {
            pillRight - pillHorizontalPad - 14f
        } else {
            pillLeft + pillHorizontalPad + 14f
        }
        if (isCompleted) {
            val checkPath = Path().apply {
                moveTo(iconCenterX - 13f, pillCenterY)
                lineTo(iconCenterX - 3f, pillCenterY + 10f)
                lineTo(iconCenterX + 15f, pillCenterY - 10f)
            }
            canvas.drawPath(checkPath, markPaint)
        } else {
            canvas.drawCircle(iconCenterX, pillCenterY, 13f, markPaint)
        }

        val baselineOffset = (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
        if (isPersian) {
            pillTextPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                headline,
                iconCenterX - 28f,
                pillCenterY - baselineOffset,
                pillTextPaint
            )
        } else {
            pillTextPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(
                headline,
                iconCenterX + 28f,
                pillCenterY - baselineOffset,
                pillTextPaint
            )
        }

        // Session Title (StaticLayout for safe wrapping and RTL support)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A5F3FC")
            textSize = 48f
            typeface = boldTypeface
        }
        val titleLayout = StaticLayout.Builder
            .obtain(title, 0, title.length, titlePaint, innerWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        canvas.save()
        canvas.translate(innerLeft, 412f)
        titleLayout.draw(canvas)
        canvas.restore()

        // Center Hero Metric Circle
        val heroCx = width / 2f
        val heroCy = 708f
        val heroRadius = 176f
        val heroTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f
            color = Color.parseColor("#164E58")
        }
        canvas.drawCircle(heroCx, heroCy, heroRadius, heroTrack)

        val heroArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor(accentHex)
        }
        canvas.drawArc(
            RectF(
                heroCx - heroRadius,
                heroCy - heroRadius,
                heroCx + heroRadius,
                heroCy + heroRadius
            ),
            -90f,
            if (isCompleted) 360f else 220f,
            false,
            heroArc
        )

        val bigMetricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
            textSize = 72f
            textAlign = Paint.Align.CENTER
            typeface = boldTypeface
        }
        val maxCircleTextWidth = (heroRadius * 2f) - 72f
        while (bigMetricPaint.measureText(bigMetric) > maxCircleTextWidth &&
            bigMetricPaint.textSize > 26f
        ) {
            bigMetricPaint.textSize -= 2f
        }
        val metricOffset = (bigMetricPaint.descent() + bigMetricPaint.ascent()) / 2f
        canvas.drawText(bigMetric, heroCx, heroCy - metricOffset, bigMetricPaint)

        // Sub-metric text safely fitted to innerWidth
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8FBEC2")
            textSize = 27f
            textAlign = Paint.Align.CENTER
            typeface = regularTypeface
        }
        while (subPaint.measureText(subMetric) > innerWidth && subPaint.textSize > 18f) {
            subPaint.textSize -= 1f
        }
        canvas.drawText(subMetric, heroCx, 952f, subPaint)

        // Bottom 3-column stats bar
        val statsBox = RectF(innerLeft, 1018f, innerRight, 1188f)
        val statsBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#113038")
        }
        canvas.drawRoundRect(statsBox, 32f, 32f, statsBg)

        val colW = statsBox.width() / 3f
        drawStatColumn(
            canvas = canvas,
            centerX = statsBox.left + colW * 0.5f,
            topY = statsBox.top,
            maxColWidth = colW - 24f,
            value = TimeFormatters.formatMinutesSummary(stats.todayMinutes, isPersian),
            label = if (isPersian) "امروز" else "TODAY",
            boldTypeface = boldTypeface,
            regularTypeface = regularTypeface
        )
        drawStatColumn(
            canvas = canvas,
            centerX = statsBox.left + colW * 1.5f,
            topY = statsBox.top,
            maxColWidth = colW - 24f,
            value = "${stats.completedCount}",
            label = if (isPersian) "تکمیل‌شده" else "COMPLETED",
            boldTypeface = boldTypeface,
            regularTypeface = regularTypeface
        )
        drawStatColumn(
            canvas = canvas,
            centerX = statsBox.left + colW * 2.5f,
            topY = statsBox.top,
            maxColWidth = colW - 24f,
            value = if (isPersian) "${stats.currentStreakDays} روز" else "${stats.currentStreakDays}d",
            label = if (isPersian) "توالی" else "STREAK",
            boldTypeface = boldTypeface,
            regularTypeface = regularTypeface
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
        maxColWidth: Float,
        value: String,
        label: String,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2DD4BF")
            textSize = 38f
            textAlign = Paint.Align.CENTER
            typeface = boldTypeface
        }
        while (valPaint.measureText(value) > maxColWidth && valPaint.textSize > 20f) {
            valPaint.textSize -= 1f
        }

        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8FBEC2")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = regularTypeface
        }
        while (lblPaint.measureText(label) > maxColWidth && lblPaint.textSize > 14f) {
            lblPaint.textSize -= 1f
        }

        canvas.drawText(value, centerX, topY + 76f, valPaint)
        canvas.drawText(label, centerX, topY + 124f, lblPaint)
    }

    private fun renderWeeklyBitmap(
        context: Context,
        stats: FocusStats,
        weeklyPoints: List<DailyFocusPoint>,
        weeklyText: String,
        isPersian: Boolean
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val regularTypeface = if (isPersian) {
            ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldTypeface = if (isPersian) {
            ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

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

        val cardRect = RectF(72f, 96f, width - 72f, height - 96f)
        val innerLeft = cardRect.left + 60f
        val innerRight = cardRect.right - 60f
        val innerWidth = innerRight - innerLeft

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

        // Header
        val iconCx = innerLeft + 44f
        val iconCy = 204f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#2DD4BF")
        }
        canvas.drawArc(
            RectF(iconCx - 36f, iconCy - 36f, iconCx + 36f, iconCy + 36f),
            -60f,
            300f,
            false,
            ringPaint
        )
        canvas.drawCircle(iconCx, iconCy, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
        })
        canvas.drawText("FOCUS", iconCx + 66f, 218f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.16f
        })

        val heartCx = innerRight - 20f
        drawVectorHeart(canvas, heartCx, 204f, 17f, Color.parseColor("#FB7185"))
        canvas.drawText(
            if (isPersian) "اختصاصی هانیه" else "For Hanieh",
            heartCx - 34f,
            213f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A5F3FC")
                textSize = 27f
                textAlign = Paint.Align.RIGHT
                typeface = boldTypeface
            }
        )

        // Headline & Hero Weekly Total
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14E0D4")
            textSize = 30f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isPersian) "گزارش ۷ روز اخیر" else "LAST 7 DAYS REPORT",
            width / 2f,
            328f,
            headerPaint
        )

        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFEFF")
            textSize = 66f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }
        while (totalPaint.measureText(weeklyText) > innerWidth && totalPaint.textSize > 28f) {
            totalPaint.textSize -= 2f
        }
        canvas.drawText(weeklyText, width / 2f, 412f, totalPaint)

        // 7-day Bar Chart Box
        val chartBox = RectF(innerLeft, 480f, innerRight, 960f)
        canvas.drawRoundRect(
            chartBox,
            32f,
            32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F2A31") }
        )

        val points = if (weeklyPoints.size == 7) weeklyPoints else List(7) {
            DailyFocusPoint("-", 0L, it == 6)
        }
        val maxMins = (points.maxOfOrNull { it.minutes } ?: 0L).coerceAtLeast(30L)
        val slotW = (chartBox.width() - 64f) / 7f
        val barAreaBottom = chartBox.bottom - 76f
        val barAreaMaxH = chartBox.height() - 160f

        points.forEachIndexed { idx, point ->
            val cx = chartBox.left + 32f + slotW * (idx + 0.5f)
            val ratio = (point.minutes.toFloat() / maxMins.toFloat()).coerceIn(0f, 1f)
            val barH = (barAreaMaxH * ratio).coerceAtLeast(10f)
            val barW = min(52f, slotW * 0.52f)

            val barColor = if (point.isToday) {
                Color.parseColor("#14E0D4")
            } else if (point.minutes > 0L) {
                Color.parseColor("#2DD4BF")
            } else {
                Color.parseColor("#1B454F")
            }

            canvas.drawRoundRect(
                RectF(cx - barW / 2f, barAreaBottom - barH, cx + barW / 2f, barAreaBottom),
                14f,
                14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColor }
            )

            if (point.minutes > 0L) {
                canvas.drawText(
                    "${point.minutes}",
                    cx,
                    barAreaBottom - barH - 14f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#A5F3FC")
                        textSize = 22f
                        textAlign = Paint.Align.CENTER
                        typeface = boldTypeface
                    }
                )
            }

            canvas.drawText(
                point.dayLabel,
                cx,
                chartBox.bottom - 28f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (point.isToday) Color.parseColor("#14E0D4") else Color.parseColor("#8FBEC2")
                    textSize = 24f
                    textAlign = Paint.Align.CENTER
                    typeface = boldTypeface
                }
            )
        }

        // Bottom 3-column stats bar
        val statsBox = RectF(innerLeft, 1018f, innerRight, 1188f)
        canvas.drawRoundRect(
            statsBox,
            32f,
            32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#113038") }
        )

        val colW = statsBox.width() / 3f
        drawStatColumn(
            canvas,
            statsBox.left + colW * 0.5f,
            statsBox.top,
            colW - 24f,
            TimeFormatters.formatMinutesSummary(stats.todayMinutes, isPersian),
            if (isPersian) "امروز" else "TODAY",
            boldTypeface,
            regularTypeface
        )
        drawStatColumn(
            canvas,
            statsBox.left + colW * 1.5f,
            statsBox.top,
            colW - 24f,
            "${stats.completedCount}",
            if (isPersian) "تکمیل‌شده" else "COMPLETED",
            boldTypeface,
            regularTypeface
        )
        drawStatColumn(
            canvas,
            statsBox.left + colW * 2.5f,
            statsBox.top,
            colW - 24f,
            if (isPersian) "${stats.currentStreakDays} روز" else "${stats.currentStreakDays}d",
            if (isPersian) "توالی" else "STREAK",
            boldTypeface,
            regularTypeface
        )

        return bitmap
    }
}
