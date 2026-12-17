package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.engine.ScreenColorMatcher
import com.example.engine.TftAutomationStateHolder
import kotlin.math.abs
import kotlin.math.roundToInt

class FloatingOverlayController(
    private val context: Context,
    private val onToggleBot: () -> Unit,
    private val onStopAll: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var hudView: View? = null
    private var hudParams: WindowManager.LayoutParams? = null
    private var statusDotView: View? = null
    private var statusTextView: TextView? = null
    private var toggleButtonView: TextView? = null

    private var pickerView: View? = null
    private var pickerParams: WindowManager.LayoutParams? = null
    private var pickerColorChip: View? = null
    private var pickerInfoText: TextView? = null
    private var activeRuleIdForPicker: String? = null

    val isShowingHud: Boolean get() = hudView != null
    val isShowingPicker: Boolean get() = pickerView != null

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).roundToInt()
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showHud(isBotActive: Boolean, keepScreenOn: Boolean, phaseLabel: String) {
        if (!canDrawOverlays()) return
        if (hudView != null) {
            updateHudState(isBotActive, keepScreenOn, phaseLabel)
            return
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(8), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EB0A0E17"))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.parseColor("#00E5FF"))
            }
            elevation = dp(8).toFloat()
        }

        val dot = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                marginEnd = dp(8)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (isBotActive) Color.parseColor("#10B981") else Color.parseColor("#F0B90B"))
            }
        }
        statusDotView = dot

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(10)
            }
        }

        val titleText = TextView(context).apply {
            text = "TFT AUTO"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val phaseText = TextView(context).apply {
            text = phaseLabel
            setTextColor(Color.parseColor("#F1F5F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
        }
        statusTextView = phaseText
        textCol.addView(titleText)
        textCol.addView(phaseText)

        val toggleBtn = TextView(context).apply {
            text = if (isBotActive) "Tạm dừng" else "Chạy"
            gravity = Gravity.CENTER
            minWidth = dp(56)
            minHeight = dp(48)
            setPadding(dp(10), 0, dp(10), 0)
            setTextColor(Color.parseColor("#0A0E17"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(if (isBotActive) Color.parseColor("#F0B90B") else Color.parseColor("#00E5FF"))
                cornerRadius = dp(16).toFloat()
            }
            setOnClickListener { onToggleBot() }
        }
        toggleButtonView = toggleBtn

        val pickBtn = TextView(context).apply {
            text = "Chấm"
            gravity = Gravity.CENTER
            minWidth = dp(48)
            minHeight = dp(48)
            setPadding(dp(8), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(48)
            ).apply {
                marginStart = dp(4)
            }
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A2538"))
                cornerRadius = dp(16).toFloat()
            }
            setOnClickListener {
                if (isShowingPicker) hidePicker() else showPicker(activeRuleIdForPicker)
            }
        }

        val closeBtn = TextView(context).apply {
            text = "✕"
            gravity = Gravity.CENTER
            minWidth = dp(48)
            minHeight = dp(48)
            setTextColor(Color.parseColor("#EF4444"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener { onStopAll() }
        }

        container.addView(dot)
        container.addView(textCol)
        container.addView(toggleBtn)
        container.addView(pickBtn)
        container.addView(closeBtn)

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            (if (isBotActive && keepScreenOn) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(48)
        }

        // Enable dragging the HUD pill anywhere over TFT
        var initialX = 0
        var initialY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).roundToInt()
                    val dy = (event.rawY - touchStartY).roundToInt()
                    if (abs(dx) > 6 || abs(dy) > 6) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }
                else -> false
            }
        }

        hudParams = params
        hudView = container
        runCatching {
            windowManager.addView(container, params)
            TftAutomationStateHolder.updateTelemetry { it.copy(isOverlayShowing = true) }
        }
    }

    fun updateHudState(isBotActive: Boolean, keepScreenOn: Boolean, phaseLabel: String) {
        val view = hudView ?: return
        val params = hudParams ?: return
        view.post {
            (statusDotView?.background as? GradientDrawable)?.setColor(
                if (isBotActive) Color.parseColor("#10B981") else Color.parseColor("#F0B90B")
            )
            statusTextView?.text = phaseLabel
            toggleButtonView?.text = if (isBotActive) "Tạm dừng" else "Chạy"
            (toggleButtonView?.background as? GradientDrawable)?.setColor(
                if (isBotActive) Color.parseColor("#F0B90B") else Color.parseColor("#00E5FF")
            )

            val newFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                (if (isBotActive && keepScreenOn) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0)
            if (params.flags != newFlags) {
                params.flags = newFlags
                runCatching { windowManager.updateViewLayout(view, params) }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showPicker(targetRuleId: String? = null) {
        if (!canDrawOverlays()) return
        activeRuleIdForPicker = targetRuleId
        if (pickerView != null) return

        val metrics = currentScreenSize()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        // Crosshair ring (48dp)
        val reticle = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#3300E5FF"))
                setStroke(dp(2), Color.parseColor("#00E5FF"))
            }
        }
        val centerDot = View(context).apply {
            layoutParams = FrameLayout.LayoutParams(dp(8), dp(8), Gravity.CENTER)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#F0B90B"))
            }
        }
        reticle.addView(centerDot)

        // Action bar below reticle
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F0121A28"))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#F0B90B"))
            }
        }

        val colorChip = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                marginEnd = dp(6)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.CYAN)
                setStroke(dp(1), Color.WHITE)
            }
        }
        pickerColorChip = colorChip

        val infoText = TextView(context).apply {
            text = "Kéo tâm"
            setTextColor(Color.parseColor("#F1F5F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(8)
            }
        }
        pickerInfoText = infoText

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (metrics.first / 2) - dp(70)
            y = (metrics.second / 2) - dp(24)
        }

        val saveBtn = TextView(context).apply {
            text = "Lưu điểm"
            gravity = Gravity.CENTER
            minWidth = dp(60)
            minHeight = dp(48)
            setPadding(dp(8), 0, dp(8), 0)
            setTextColor(Color.parseColor("#0A0E17"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#10B981"))
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener {
                val (normX, normY) = computeReticleNormalizedCoords(root, reticle, params)
                val sampled = TftAutomationStateHolder.sampleColorAt(normX, normY)
                    ?: Color.rgb(26, 184, 184)
                TftAutomationStateHolder.onCoordinateCalibrated?.invoke(
                    activeRuleIdForPicker,
                    normX,
                    normY,
                    sampled
                )
                TftAutomationStateHolder.addLog(
                    "Đã chấm điểm (${(normX * 100).roundToInt()}%, ${(normY * 100).roundToInt()}%) • Màu ${ScreenColorMatcher.toHexString(sampled)}",
                    isAction = true
                )
                hidePicker()
            }
        }

        val cancelBtn = TextView(context).apply {
            text = "Đóng"
            gravity = Gravity.CENTER
            minWidth = dp(48)
            minHeight = dp(48)
            setPadding(dp(6), 0, dp(6), 0)
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setOnClickListener { hidePicker() }
        }

        panel.addView(colorChip)
        panel.addView(infoText)
        panel.addView(saveBtn)
        panel.addView(cancelBtn)

        root.addView(reticle)
        root.addView(panel)

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        root.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).roundToInt()
                    params.y = startY + (event.rawY - touchY).roundToInt()
                    runCatching { windowManager.updateViewLayout(root, params) }
                    val (nx, ny) = computeReticleNormalizedCoords(root, reticle, params)
                    val sampled = TftAutomationStateHolder.sampleColorAt(nx, ny)
                    if (sampled != null) {
                        (colorChip.background as? GradientDrawable)?.setColor(sampled)
                        infoText.text = "${(nx * 100).roundToInt()}%,${(ny * 100).roundToInt()}% ${ScreenColorMatcher.toHexString(sampled)}"
                    } else {
                        infoText.text = "${(nx * 100).roundToInt()}%,${(ny * 100).roundToInt()}%"
                    }
                    true
                }
                else -> false
            }
        }

        pickerParams = params
        pickerView = root
        runCatching { windowManager.addView(root, params) }
    }

    private fun computeReticleNormalizedCoords(
        root: View,
        reticle: View,
        params: WindowManager.LayoutParams
    ): Pair<Float, Float> {
        val (w, h) = currentScreenSize()
        val rootWidth = if (root.width > 0) root.width else dp(180)
        val reticleSize = if (reticle.width > 0) reticle.width else dp(48)
        val centerX = params.x + (rootWidth / 2f)
        val centerY = params.y + (reticleSize / 2f)
        val normX = (centerX / w.coerceAtLeast(1)).coerceIn(0f, 1f)
        val normY = (centerY / h.coerceAtLeast(1)).coerceIn(0f, 1f)
        return normX to normY
    }

    private fun currentScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            dm.widthPixels to dm.heightPixels
        }
    }

    fun hidePicker() {
        pickerView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        pickerView = null
        pickerParams = null
        pickerColorChip = null
        pickerInfoText = null
    }

    fun hideAll() {
        hidePicker()
        hudView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        hudView = null
        hudParams = null
        statusDotView = null
        statusTextView = null
        toggleButtonView = null
        TftAutomationStateHolder.updateTelemetry { it.copy(isOverlayShowing = false) }
    }
}
