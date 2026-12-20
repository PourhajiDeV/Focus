package com.focus.app.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.focus.app.ui.MainActivity
import com.focus.app.util.GuideStep
import com.focus.app.util.HideAppGuideHelper
import com.focus.app.util.PhoneBrand
import kotlin.math.abs

/**
 * Lightweight, user-initiated floating step-by-step card shown above Android Settings
 * to guide users through hiding blocked app icons using their device's built-in launcher controls.
 */
class HideGuideOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var params: WindowManager.LayoutParams? = null

    private var brand: PhoneBrand = PhoneBrand.detectCurrent()
    private var isPersian: Boolean = true
    private var steps: List<GuideStep> = emptyList()
    private var currentIndex: Int = 0

    private lateinit var badgeView: TextView
    private lateinit var titleView: TextView
    private lateinit var detailView: TextView
    private lateinit var dotsLayout: LinearLayout
    private lateinit var prevBtn: TextView
    private lateinit var nextBtn: TextView

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        brand = PhoneBrand.fromId(intent?.getStringExtra(EXTRA_BRAND_ID))
        isPersian = intent?.getBooleanExtra(EXTRA_IS_PERSIAN, true) ?: true
        steps = HideAppGuideHelper.getSteps(brand)
        currentIndex = 0

        if (overlayView == null) {
            showOverlay()
        } else {
            updateStepContent()
        }

        return START_NOT_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlay() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val widthPx = (resources.displayMetrics.widthPixels - dp(28)).coerceAtMost(dp(420))
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(42)
        }
        params = lp

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (isPersian) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(dp(16), dp(12), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#F00C151B"))
                setStroke(dp(1), Color.parseColor("#2DD4BF"))
            }
            elevation = dp(10).toFloat()
        }

        // Top drag handle bar
        val handle = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(4).toFloat()
                setColor(Color.parseColor("#55FFFFFF"))
            }
        }
        root.addView(
            handle,
            LinearLayout.LayoutParams(dp(40), dp(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(10)
            }
        )

        // Header row (step badge + close button)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        badgeView = TextView(this).apply {
            setTextColor(Color.parseColor("#2DD4BF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
        }
        header.addView(
            badgeView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        val closeBtn = TextView(this).apply {
            text = "×"
            setTextColor(Color.parseColor("#CCFFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { stopSelf() }
        }
        header.addView(closeBtn)
        root.addView(header)

        // Step Title
        titleView = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(6), 0, dp(3))
        }
        root.addView(titleView)

        // Step Detail
        detailView = TextView(this).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        root.addView(detailView)

        // Footer row: dots + Prev + Next/Done
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, 0)
        }

        dotsLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        footer.addView(
            dotsLayout,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        prevBtn = TextView(this).apply {
            text = if (isPersian) "قبلی" else "Back"
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#22FFFFFF"))
            }
            setOnClickListener {
                if (currentIndex > 0) {
                    currentIndex--
                    updateStepContent()
                }
            }
        }
        footer.addView(
            prevBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(8)
            }
        )

        nextBtn = TextView(this).apply {
            setTextColor(Color.parseColor("#041417"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#2DD4BF"))
            }
            setOnClickListener {
                if (currentIndex < steps.lastIndex) {
                    currentIndex++
                    updateStepContent()
                } else {
                    val openFocus = Intent(this@HideGuideOverlayService, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        putExtra(MainActivity.EXTRA_OPEN_TAB, 1)
                    }
                    runCatching { startActivity(openFocus) }
                    stopSelf()
                }
            }
        }
        footer.addView(nextBtn)
        root.addView(footer)

        // Allow vertical dragging so the floating guide never covers a Settings row
        var startY = 0
        var startRawY = 0f
        var dragging = false
        root.setOnTouchListener { _, event ->
            val currentParams = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startY = currentParams.y
                    startRawY = event.rawY
                    dragging = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = startRawY - event.rawY
                    if (abs(delta) > dp(6)) {
                        dragging = true
                        val maxY = resources.displayMetrics.heightPixels - dp(190)
                        currentParams.y = (startY + delta.toInt()).coerceIn(dp(16), maxY)
                        runCatching { windowManager?.updateViewLayout(root, currentParams) }
                    }
                    dragging
                }
                else -> false
            }
        }

        overlayView = root
        updateStepContent()
        runCatching { wm.addView(root, lp) }.onFailure { stopSelf() }
    }

    private fun updateStepContent() {
        val step = steps.getOrNull(currentIndex) ?: return
        val total = steps.size
        val num = currentIndex + 1

        val brandLabel = if (isPersian) brand.faName else brand.enName
        badgeView.text = if (isPersian) {
            "راهنمای $brandLabel • مرحله $num از $total"
        } else {
            "$brandLabel Guide • Step $num/$total"
        }
        titleView.text = if (isPersian) step.titleFa else step.titleEn
        detailView.text = if (isPersian) step.detailFa else step.detailEn

        prevBtn.visibility = if (currentIndex == 0) View.INVISIBLE else View.VISIBLE
        nextBtn.text = if (currentIndex == steps.lastIndex) {
            if (isPersian) "تموم شد" else "Done"
        } else {
            if (isPersian) "مرحله بعد" else "Next"
        }

        dotsLayout.removeAllViews()
        for (i in steps.indices) {
            val active = i == currentIndex
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(6).toFloat()
                    setColor(
                        if (active) Color.parseColor("#2DD4BF")
                        else Color.parseColor("#44FFFFFF")
                    )
                }
            }
            dotsLayout.addView(
                dot,
                LinearLayout.LayoutParams(if (active) dp(18) else dp(7), dp(6)).apply {
                    marginEnd = dp(5)
                }
            )
        }
    }

    override fun onDestroy() {
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        const val EXTRA_BRAND_ID = "extra_brand_id"
        const val EXTRA_IS_PERSIAN = "extra_is_persian"

        fun startLiveGuide(context: Context, brand: PhoneBrand, isPersian: Boolean) {
            val serviceIntent = Intent(context, HideGuideOverlayService::class.java).apply {
                putExtra(EXTRA_BRAND_ID, brand.id)
                putExtra(EXTRA_IS_PERSIAN, isPersian)
            }
            runCatching { context.startService(serviceIntent) }
            HideAppGuideHelper.openBestSettingsScreen(context, brand)
        }
    }
}
