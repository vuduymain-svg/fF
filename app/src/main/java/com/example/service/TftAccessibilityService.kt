package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.graphics.Path
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import com.example.engine.TftAutomationStateHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.random.Random

class TftAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        _instance.value = this
        _isConnected.value = true
        TftAutomationStateHolder.addLog("Dịch vụ Trợ năng (Tự động chạm) đã kết nối.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen observation is handled via MediaProjection for game canvases.
    }

    override fun onInterrupt() {
        // Required override.
    }

    override fun onDestroy() {
        _isConnected.value = false
        _instance.value = null
        TftAutomationStateHolder.addLog("Dịch vụ Trợ năng đã ngắt kết nối.")
        super.onDestroy()
    }

    suspend fun dispatchHumanTap(
        xPx: Float,
        yPx: Float,
        maxWidthPx: Float,
        maxHeightPx: Float,
        jitterPx: Float = 12f
    ): Boolean {
        val offsetX = if (jitterPx > 0f) Random.nextFloat() * jitterPx * 2f - jitterPx else 0f
        val offsetY = if (jitterPx > 0f) Random.nextFloat() * jitterPx * 2f - jitterPx else 0f
        val safeMaxX = (maxWidthPx - 2f).coerceAtLeast(2f)
        val safeMaxY = (maxHeightPx - 2f).coerceAtLeast(2f)
        val finalX = (xPx + offsetX).coerceIn(2f, safeMaxX)
        val finalY = (yPx + offsetY).coerceIn(2f, safeMaxY)

        val path = Path().apply {
            moveTo(finalX, finalY)
        }
        val tapDuration = Random.nextLong(48L, 95L)
        val stroke = GestureDescription.StrokeDescription(path, 0L, tapDuration)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        return suspendCancellableCoroutine { continuation ->
            try {
                val dispatched = dispatchGesture(
                    gesture,
                    object : GestureResultCallback() {
                        override fun onCompleted(gestureDescription: GestureDescription?) {
                            if (continuation.isActive) continuation.resume(true)
                        }

                        override fun onCancelled(gestureDescription: GestureDescription?) {
                            if (continuation.isActive) continuation.resume(false)
                        }
                    },
                    null
                )
                if (!dispatched && continuation.isActive) {
                    continuation.resume(false)
                }
            } catch (_: Throwable) {
                if (continuation.isActive) continuation.resume(false)
            }
        }
    }

    companion object {
        private val _instance = MutableStateFlow<TftAccessibilityService?>(null)
        val instance: StateFlow<TftAccessibilityService?> = _instance.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun isEnabledInSettings(context: Context): Boolean {
            if (_isConnected.value) return true
            return runCatching {
                val expectedComponent = ComponentName(context, TftAccessibilityService::class.java)
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ) ?: return false

                val splitter = TextUtils.SimpleStringSplitter(':')
                splitter.setString(enabledServices)
                while (splitter.hasNext()) {
                    val componentName = ComponentName.unflattenFromString(splitter.next())
                    if (componentName == expectedComponent) {
                        return true
                    }
                }
                false
            }.getOrDefault(false)
        }
    }
}
