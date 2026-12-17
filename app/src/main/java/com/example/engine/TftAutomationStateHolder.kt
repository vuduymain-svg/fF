package com.example.engine

import android.graphics.Bitmap
import com.example.model.AutomationLogEntry
import com.example.model.AutomationSettings
import com.example.model.TftTriggerRule
import com.example.model.VisionTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

object TftAutomationStateHolder {

    private val _telemetry = MutableStateFlow(VisionTelemetry())
    val telemetry: StateFlow<VisionTelemetry> = _telemetry.asStateFlow()

    private val _latestRules = MutableStateFlow<List<TftTriggerRule>>(emptyList())
    val latestRules: StateFlow<List<TftTriggerRule>> = _latestRules.asStateFlow()

    private val _latestSettings = MutableStateFlow(AutomationSettings())
    val latestSettings: StateFlow<AutomationSettings> = _latestSettings.asStateFlow()

    @Volatile
    private var latestFrameBitmap: Bitmap? = null
    private val frameLock = Any()

    private val logIdSeq = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    // Callback triggered when user picks a coordinate + color from the floating crosshair
    var onCoordinateCalibrated: ((ruleId: String?, xNorm: Float, yNorm: Float, colorInt: Int) -> Unit)? = null

    fun updateRules(rules: List<TftTriggerRule>) {
        _latestRules.value = rules
    }

    fun updateSettings(settings: AutomationSettings) {
        _latestSettings.value = settings
    }

    fun updateTelemetry(transform: (VisionTelemetry) -> VisionTelemetry) {
        _telemetry.update(transform)
    }

    fun addLog(message: String, isAction: Boolean = false) {
        val entry = AutomationLogEntry(
            id = logIdSeq.getAndIncrement(),
            timestamp = timeFormat.format(Date()),
            message = message,
            isAction = isAction
        )
        _telemetry.update { state ->
            state.copy(logs = (listOf(entry) + state.logs).take(60))
        }
    }

    fun updateLatestFrame(bitmap: Bitmap) {
        synchronized(frameLock) {
            val old = latestFrameBitmap
            latestFrameBitmap = bitmap
            if (old != null && old !== bitmap && !old.isRecycled) {
                old.recycle()
            }
        }
    }

    fun sampleColorAt(xNorm: Float, yNorm: Float): Int? {
        synchronized(frameLock) {
            val bmp = latestFrameBitmap ?: return null
            return ScreenColorMatcher.sampleAverageColor(bmp, xNorm, yNorm, patchRadius = 3)
        }
    }

    fun clearFrame() {
        synchronized(frameLock) {
            val old = latestFrameBitmap
            latestFrameBitmap = null
            if (old != null && !old.isRecycled) {
                old.recycle()
            }
        }
    }
}
