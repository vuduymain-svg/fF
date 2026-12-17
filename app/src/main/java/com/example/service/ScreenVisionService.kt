package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.engine.ScreenColorMatcher
import com.example.engine.TftAutomationStateHolder
import com.example.model.TftPresetMode
import com.example.model.TftTriggerRule
import com.example.model.TriggerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import kotlin.math.roundToInt
import kotlin.random.Random

class ScreenVisionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var engineJob: Job? = null
    private var uptimeJob: Job? = null

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val displayLock = Any()

    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    @Volatile
    private var fullWidthPx: Int = 1080
    @Volatile
    private var fullHeightPx: Int = 2400
    private var captureScale = 0.5f
    @Volatile
    private var densityDpi: Int = DisplayMetrics.DENSITY_DEFAULT

    private var overlayController: FloatingOverlayController? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val lastTriggerTimes = mutableMapOf<String, Long>()
    private var lastMatchFinishedStamp = 0L

    @Volatile
    private var isStopping = false

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            if (isStopping) return
            TftAutomationStateHolder.addLog(
                "Hệ thống đã ngắt quay màn hình. Hãy chọn 'Toàn màn hình' khi cấp quyền quay màn hình."
            )
            mainHandler.post { stopVisionAndSelf() }
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            handlePotentialOrientationOrSizeChange()
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        captureThread = HandlerThread("TftVisionCapture").apply { start() }
        captureHandler = Handler(captureThread!!.looper)

        overlayController = FloatingOverlayController(
            context = this,
            onToggleBot = { toggleBotActive() },
            onStopAll = { stopVisionAndSelf() }
        )
        val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        dm.registerDisplayListener(displayListener, mainHandler)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handlePotentialOrientationOrSizeChange()
    }

    private fun handlePotentialOrientationOrSizeChange() {
        if (isStopping || mediaProjection == null) return
        val (newW, newH, newDpi) = readCurrentScreenMetrics()
        if (newW <= 0 || newH <= 0) return
        if (newW != fullWidthPx || newH != fullHeightPx) {
            fullWidthPx = newW
            fullHeightPx = newH
            densityDpi = newDpi
            TftAutomationStateHolder.updateTelemetry {
                it.copy(
                    screenWidthPx = newW,
                    screenHeightPx = newH,
                    isLandscapeDetected = newW > newH
                )
            }
            TftAutomationStateHolder.addLog(
                if (newW > newH) "Phát hiện xoay ngang (${newW}×${newH})"
                else "Phát hiện xoay dọc (${newW}×${newH})"
            )
            captureHandler?.post {
                resizeVirtualDisplaySafely(newW, newH, newDpi)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_VISION -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode == Activity.RESULT_OK && resultData != null) {
                    isStopping = false
                    try {
                        promoteToForeground(isActiveBot = true)
                        startCapture(resultCode, resultData)
                        setBotActive(true)
                        showOverlayIfPermitted()
                    } catch (t: Throwable) {
                        TftAutomationStateHolder.addLog("Lỗi khởi động nhìn màn hình: ${t.message}")
                        stopVisionAndSelf()
                    }
                } else {
                    TftAutomationStateHolder.addLog("Không nhận được quyền quay màn hình.")
                    stopSelf()
                }
            }
            ACTION_TOGGLE_BOT -> toggleBotActive()
            ACTION_SHOW_OVERLAY -> showOverlayIfPermitted()
            ACTION_START_PICKER -> {
                val ruleId = intent.getStringExtra(EXTRA_TARGET_RULE_ID)
                mainHandler.post {
                    if (overlayController?.canDrawOverlays() == true) {
                        val state = TftAutomationStateHolder.telemetry.value
                        val settings = TftAutomationStateHolder.latestSettings.value
                        overlayController?.showHud(
                            state.isBotActive,
                            settings.keepScreenOn,
                            state.currentPhaseLabel
                        )
                        overlayController?.showPicker(ruleId)
                    }
                }
            }
            ACTION_STOP_SERVICE -> stopVisionAndSelf()
        }
        return START_NOT_STICKY
    }

    private fun promoteToForeground(isActiveBot: Boolean) {
        val notification = buildNotification(isActiveBot)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startCapture(resultCode: Int, resultData: Intent) {
        val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        synchronized(displayLock) {
            runCatching { virtualDisplay?.release() }
            virtualDisplay = null
            runCatching { imageReader?.close() }
            imageReader = null
            runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
            runCatching { mediaProjection?.stop() }
            mediaProjection = null
        }

        val projection = projectionManager.getMediaProjection(resultCode, resultData)
        if (projection == null) {
            TftAutomationStateHolder.addLog("Khởi tạo MediaProjection thất bại.")
            stopVisionAndSelf()
            return
        }
        mediaProjection = projection
        projection.registerCallback(projectionCallback, mainHandler)

        val (w, h, dpi) = readCurrentScreenMetrics()
        fullWidthPx = w
        fullHeightPx = h
        densityDpi = dpi

        TftAutomationStateHolder.updateTelemetry {
            it.copy(
                isVisionRunning = true,
                screenWidthPx = w,
                screenHeightPx = h,
                isLandscapeDetected = w > h,
                currentPhaseLabel = if (w > h) "Đang quét màn hình TFT" else "Chờ xoay ngang vào TFT"
            )
        }
        TftAutomationStateHolder.addLog("Đã bật nhìn màn hình trực tiếp (${w}×${h}).")

        createInitialVirtualDisplay(projection, w, h, dpi)
        startAutomationLoops()
    }

    private fun createInitialVirtualDisplay(
        projection: MediaProjection,
        widthPx: Int,
        heightPx: Int,
        dpi: Int
    ) {
        val capW = (widthPx * captureScale).roundToInt().coerceAtLeast(320)
        val capH = (heightPx * captureScale).roundToInt().coerceAtLeast(180)
        val handler = captureHandler ?: mainHandler

        val reader = createImageReader(capW, capH, handler)
        synchronized(displayLock) {
            imageReader = reader
            virtualDisplay = projection.createVirtualDisplay(
                "TftScreenVisionDisplay",
                capW,
                capH,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                handler
            )
        }
    }

    /**
     * Android 14+ forbids calling createVirtualDisplay() again after releasing a VirtualDisplay
     * on the same MediaProjection token. Reuse VirtualDisplay via resize() + setSurface().
     */
    private fun resizeVirtualDisplaySafely(widthPx: Int, heightPx: Int, dpi: Int) {
        if (isStopping) return
        val capW = (widthPx * captureScale).roundToInt().coerceAtLeast(320)
        val capH = (heightPx * captureScale).roundToInt().coerceAtLeast(180)
        val handler = captureHandler ?: mainHandler

        synchronized(displayLock) {
            val vd = virtualDisplay ?: return
            val oldReader = imageReader
            try {
                val newReader = createImageReader(capW, capH, handler)
                vd.resize(capW, capH, dpi)
                vd.setSurface(newReader.surface)
                imageReader = newReader
                runCatching { oldReader?.close() }
            } catch (t: Throwable) {
                TftAutomationStateHolder.addLog("Cảnh báo xoay màn hình: ${t.message}")
            }
        }
    }

    private fun createImageReader(capW: Int, capH: Int, handler: Handler): ImageReader {
        val reader = ImageReader.newInstance(capW, capH, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener({ imgReader ->
            if (isStopping) return@setOnImageAvailableListener
            val image = try {
                imgReader.acquireLatestImage()
            } catch (_: Throwable) {
                null
            } ?: return@setOnImageAvailableListener

            try {
                val plane = image.planes.firstOrNull() ?: return@setOnImageAvailableListener
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride.coerceAtLeast(4)
                val rowStride = plane.rowStride
                val imgW = image.width.coerceAtLeast(1)
                val imgH = image.height.coerceAtLeast(1)
                val rowPadding = (rowStride - pixelStride * imgW).coerceAtLeast(0)

                val cleanBitmap = if (rowPadding == 0 && buffer.remaining() >= imgW * imgH * pixelStride) {
                    Bitmap.createBitmap(imgW, imgH, Bitmap.Config.ARGB_8888).apply {
                        copyPixelsFromBuffer(buffer)
                    }
                } else {
                    // Copy row-by-row to handle Adreno/Mali stride padding and omitted trailing bytes
                    val rowBytes = imgW * pixelStride
                    val tightBuffer = ByteBuffer.allocateDirect(rowBytes * imgH)
                    val rowArray = ByteArray(rowBytes)
                    val startPos = buffer.position()
                    for (row in 0 until imgH) {
                        val rowOffset = startPos + row * rowStride
                        if (rowOffset + rowBytes <= buffer.limit()) {
                            buffer.position(rowOffset)
                            buffer.get(rowArray, 0, rowBytes)
                            tightBuffer.put(rowArray)
                        } else {
                            val avail = (buffer.limit() - rowOffset).coerceAtLeast(0)
                            if (avail > 0) {
                                buffer.position(rowOffset)
                                buffer.get(rowArray, 0, avail)
                            }
                            tightBuffer.put(rowArray)
                        }
                    }
                    tightBuffer.rewind()
                    Bitmap.createBitmap(imgW, imgH, Bitmap.Config.ARGB_8888).apply {
                        copyPixelsFromBuffer(tightBuffer)
                    }
                }

                TftAutomationStateHolder.updateLatestFrame(cleanBitmap)
            } catch (_: Throwable) {
                // Ignore transient frame copy glitches during app switch or orientation change
            } finally {
                runCatching { image.close() }
            }
        }, handler)
        return reader
    }

    private fun startAutomationLoops() {
        engineJob?.cancel()
        uptimeJob?.cancel()

        uptimeJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                if (TftAutomationStateHolder.telemetry.value.isBotActive) {
                    TftAutomationStateHolder.updateTelemetry {
                        it.copy(uptimeSeconds = it.uptimeSeconds + 1L)
                    }
                }
            }
        }

        engineJob = serviceScope.launch {
            while (isActive) {
                try {
                    val settings = TftAutomationStateHolder.latestSettings.value
                    val telemetry = TftAutomationStateHolder.telemetry.value

                    if (!telemetry.isBotActive) {
                        delay(450L)
                        continue
                    }

                    val curW = fullWidthPx
                    val curH = fullHeightPx
                    val isLandscape = curW > curH
                    val rules = TftAutomationStateHolder.latestRules.value.filter { it.enabled }
                    val a11yService = TftAccessibilityService.instance.value

                    if (!isLandscape) {
                        updatePhaseAndHud("Chờ mở game TFT (Xoay ngang)")
                        delay(900L)
                        continue
                    }

                    if (a11yService == null) {
                        updatePhaseAndHud("Thiếu quyền Trợ năng")
                        delay(1200L)
                        continue
                    }

                    val now = System.currentTimeMillis()
                    var executedRule: TftTriggerRule? = null

                    // Priority 1: Color-matched UI prompts (Accept, Continue, Find Match)
                    for (rule in rules.filter { it.type == TriggerType.COLOR_MATCH }) {
                        val lastFired = lastTriggerTimes[rule.id] ?: 0L
                        if (now - lastFired < rule.cooldownSec * 1000L) continue

                        val sampledColor = TftAutomationStateHolder.sampleColorAt(rule.xNorm, rule.yNorm)
                            ?: continue
                        val dist = ScreenColorMatcher.colorDistance(sampledColor, rule.targetColorInt)
                        if (dist <= rule.colorTolerance) {
                            val tapX = rule.xNorm * curW
                            val tapY = rule.yNorm * curH
                            val jitterPx = settings.jitterDp * (densityDpi / 160f)
                            val ok = a11yService.dispatchHumanTap(
                                tapX, tapY, curW.toFloat(), curH.toFloat(), jitterPx
                            )
                            if (ok) {
                                lastTriggerTimes[rule.id] = now
                                executedRule = rule
                                val sampledHex = ScreenColorMatcher.toHexString(sampledColor)
                                val confidence = ScreenColorMatcher.matchConfidencePercent(dist)
                                handlePostRuleAction(rule, confidence, sampledHex)
                                break
                            }
                        }
                    }

                    // Priority 2: Periodic in-game actions when no UI prompt matched
                    if (executedRule == null) {
                        val openShopRule = rules.firstOrNull {
                            it.id == "open_shop" && it.type == TriggerType.PERIODIC_TAP
                        }
                        val firstBuyRule = rules.firstOrNull {
                            it.id.startsWith("buy_shop_") && it.type == TriggerType.PERIODIC_TAP
                        }
                        val jitterPx = settings.jitterDp * (densityDpi / 160f)

                        if (settings.presetMode == TftPresetMode.COMBO_1M_XP_30S_SHOP &&
                            openShopRule != null && firstBuyRule != null
                        ) {
                            val lastShopCycle = lastTriggerTimes[openShopRule.id] ?: 0L
                            if (now - lastShopCycle >= openShopRule.cooldownSec * 1000L) {
                                val shopBtnColor = TftAutomationStateHolder.sampleColorAt(
                                    openShopRule.xNorm,
                                    openShopRule.yNorm
                                )
                                val isShopAlreadyOpen = shopBtnColor != null &&
                                    android.graphics.Color.red(shopBtnColor) > 130 &&
                                    android.graphics.Color.green(shopBtnColor) > 95 &&
                                    (android.graphics.Color.red(shopBtnColor) - android.graphics.Color.blue(shopBtnColor)) > 35

                                var tapsCounted = 0
                                if (!isShopAlreadyOpen) {
                                    val opened = a11yService.dispatchHumanTap(
                                        openShopRule.xNorm * curW,
                                        openShopRule.yNorm * curH,
                                        curW.toFloat(),
                                        curH.toFloat(),
                                        jitterPx
                                    )
                                    if (opened) {
                                        tapsCounted++
                                        delay(650L)
                                    }
                                }

                                val bought = a11yService.dispatchHumanTap(
                                    firstBuyRule.xNorm * curW,
                                    firstBuyRule.yNorm * curH,
                                    curW.toFloat(),
                                    curH.toFloat(),
                                    jitterPx
                                )
                                if (bought) {
                                    tapsCounted++
                                }

                                if (tapsCounted > 0) {
                                    lastTriggerTimes[openShopRule.id] = now
                                    lastTriggerTimes[firstBuyRule.id] = now
                                    executedRule = firstBuyRule
                                    val actionMsg = if (isShopAlreadyOpen) {
                                        "Tổ hợp 30s: Cửa hàng đang mở -> Mua 1 tướng"
                                    } else {
                                        "Tổ hợp 30s: Mở Cửa hàng -> Mua 1 tướng"
                                    }
                                    TftAutomationStateHolder.updateTelemetry {
                                        it.copy(
                                            totalTaps = it.totalTaps + tapsCounted,
                                            lastMatchedRuleName = firstBuyRule.name,
                                            currentPhaseLabel = actionMsg
                                        )
                                    }
                                    TftAutomationStateHolder.addLog(actionMsg, isAction = true)
                                    updateHudOnly()
                                }
                            }
                        }

                        if (executedRule == null) {
                            for (rule in rules.filter { it.type == TriggerType.PERIODIC_TAP }) {
                                if (settings.presetMode == TftPresetMode.COMBO_1M_XP_30S_SHOP &&
                                    (rule.id == "open_shop" || rule.id == "buy_shop_1")
                                ) {
                                    continue
                                }
                                val lastFired = lastTriggerTimes[rule.id] ?: 0L
                                if (now - lastFired < rule.cooldownSec * 1000L) continue

                                val tapX = rule.xNorm * curW
                                val tapY = rule.yNorm * curH
                                val ok = a11yService.dispatchHumanTap(
                                    tapX, tapY, curW.toFloat(), curH.toFloat(), jitterPx
                                )
                                if (ok) {
                                    lastTriggerTimes[rule.id] = now
                                    executedRule = rule
                                    TftAutomationStateHolder.updateTelemetry {
                                        it.copy(
                                            totalTaps = it.totalTaps + 1,
                                            lastMatchedRuleName = rule.name,
                                            currentPhaseLabel = "Treo trận: ${rule.name}"
                                        )
                                    }
                                    TftAutomationStateHolder.addLog("Thực hiện: ${rule.name}", isAction = true)
                                    updateHudOnly()
                                    break
                                }
                            }
                        }
                    }

                    val jitterDelay = if (settings.randomDelayMs > 0) {
                        Random.nextLong(0L, settings.randomDelayMs.toLong() + 1L)
                    } else 0L
                    delay((settings.scanIntervalMs + jitterDelay).coerceAtLeast(350L))
                } catch (t: Throwable) {
                    TftAutomationStateHolder.addLog("Lỗi vòng quét: ${t.message}")
                    delay(1000L)
                }
            }
        }
    }

    private fun handlePostRuleAction(
        rule: TftTriggerRule,
        confidence: Int,
        sampledHex: String
    ) {
        val settings = TftAutomationStateHolder.latestSettings.value
        val now = System.currentTimeMillis()
        var shouldAutoStop = false

        TftAutomationStateHolder.updateTelemetry { state ->
            val nextAccepts = if (rule.id == "accept_match") state.acceptsClicked + 1 else state.acceptsClicked
            val nextMatches = if (rule.id == "find_match" || rule.id == "continue_endgame") {
                if (now - lastMatchFinishedStamp > 45_000L) {
                    lastMatchFinishedStamp = now
                    state.matchesCompleted + 1
                } else {
                    state.matchesCompleted
                }
            } else {
                state.matchesCompleted
            }

            if (settings.autoStopMatches > 0 && nextMatches >= settings.autoStopMatches) {
                shouldAutoStop = true
            }

            state.copy(
                acceptsClicked = nextAccepts,
                matchesCompleted = nextMatches,
                totalTaps = state.totalTaps + 1,
                lastMatchedRuleName = rule.name,
                lastSampledHex = sampledHex,
                currentPhaseLabel = "Đã chạm: ${rule.name}"
            )
        }

        TftAutomationStateHolder.addLog(
            "Khớp '${rule.name}' ($confidence% • $sampledHex) -> Đã chạm",
            isAction = true
        )

        if (settings.presetMode == TftPresetMode.QUEUE_ONLY && rule.id == "accept_match") {
            TftAutomationStateHolder.addLog("Chế độ Chỉ Nhận Trận: Tự động tạm dừng để bạn vào game.")
            setBotActive(false)
        } else if (shouldAutoStop) {
            TftAutomationStateHolder.addLog("Đã đạt giới hạn ${settings.autoStopMatches} trận. Tạm dừng treo máy.")
            setBotActive(false)
        } else {
            updateHudOnly()
        }
    }

    private fun toggleBotActive() {
        val current = TftAutomationStateHolder.telemetry.value.isBotActive
        setBotActive(!current)
    }

    private fun setBotActive(active: Boolean) {
        val phase = if (active) {
            if (fullWidthPx > fullHeightPx) "Đang quét màn hình TFT" else "Chờ mở TFT ngang"
        } else {
            "Đang tạm dừng"
        }
        TftAutomationStateHolder.updateTelemetry {
            it.copy(isBotActive = active, currentPhaseLabel = phase)
        }
        TftAutomationStateHolder.addLog(if (active) "Bắt đầu tự động treo TFT." else "Đã tạm dừng tự động.")
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, buildNotification(active))
        }
        updateHudOnly()
    }

    private fun updatePhaseAndHud(label: String) {
        TftAutomationStateHolder.updateTelemetry { it.copy(currentPhaseLabel = label) }
        updateHudOnly()
    }

    private fun updateHudOnly() {
        mainHandler.post {
            val state = TftAutomationStateHolder.telemetry.value
            val settings = TftAutomationStateHolder.latestSettings.value
            overlayController?.updateHudState(
                isBotActive = state.isBotActive,
                keepScreenOn = settings.keepScreenOn,
                phaseLabel = state.currentPhaseLabel
            )
        }
    }

    private fun showOverlayIfPermitted() {
        mainHandler.post {
            if (overlayController?.canDrawOverlays() == true) {
                val state = TftAutomationStateHolder.telemetry.value
                val settings = TftAutomationStateHolder.latestSettings.value
                overlayController?.showHud(
                    isBotActive = state.isBotActive,
                    keepScreenOn = settings.keepScreenOn,
                    phaseLabel = state.currentPhaseLabel
                )
            }
        }
    }

    private fun readCurrentScreenMetrics(): Triple<Int, Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dpi = resources.displayMetrics.densityDpi
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            Triple(bounds.width(), bounds.height(), dpi)
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            Triple(dm.widthPixels, dm.heightPixels, dm.densityDpi)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(isActiveBot: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, ScreenVisionService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tft)
            .setContentTitle(
                if (isActiveBot) getString(R.string.notification_title_running)
                else getString(R.string.notification_title_paused)
            )
            .setContentText("Đang phân tích màn hình & tự động thao tác")
            .setContentIntent(openPending)
            .setOngoing(true)
            .addAction(0, getString(R.string.notification_action_stop), stopPending)
            .build()
    }

    private fun stopVisionAndSelf() {
        if (isStopping) return
        isStopping = true
        engineJob?.cancel()
        uptimeJob?.cancel()

        synchronized(displayLock) {
            runCatching { virtualDisplay?.release() }
            virtualDisplay = null
            runCatching { imageReader?.close() }
            imageReader = null
            runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
            runCatching { mediaProjection?.stop() }
            mediaProjection = null
        }

        TftAutomationStateHolder.clearFrame()
        TftAutomationStateHolder.updateTelemetry {
            it.copy(
                isVisionRunning = false,
                isBotActive = false,
                isOverlayShowing = false,
                currentPhaseLabel = "Đã dừng"
            )
        }
        mainHandler.post {
            overlayController?.hideAll()
        }
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onDestroy() {
        isStopping = true
        val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        runCatching { dm.unregisterDisplayListener(displayListener) }
        mainHandler.post { overlayController?.hideAll() }
        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "tft_vision_channel"
        const val NOTIFICATION_ID = 1042

        const val ACTION_START_VISION = "com.example.action.START_VISION"
        const val ACTION_TOGGLE_BOT = "com.example.action.TOGGLE_BOT"
        const val ACTION_SHOW_OVERLAY = "com.example.action.SHOW_OVERLAY"
        const val ACTION_START_PICKER = "com.example.action.START_PICKER"
        const val ACTION_STOP_SERVICE = "com.example.action.STOP_SERVICE"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val EXTRA_TARGET_RULE_ID = "extra_target_rule_id"
    }
}
