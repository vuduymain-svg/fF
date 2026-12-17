package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.data.TftPresets
import com.example.engine.TftAutomationStateHolder
import com.example.model.AutomationSettings
import com.example.model.TftPresetMode
import com.example.model.TftTriggerRule
import com.example.model.TriggerType
import com.example.model.VisionTelemetry
import com.example.service.ScreenVisionService
import com.example.service.TftAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class PermissionStatus(
    val accessibilityEnabled: Boolean = false,
    val overlayEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true
)

class TftViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    private val _permissions = MutableStateFlow(PermissionStatus())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    val settings: StateFlow<AutomationSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AutomationSettings())

    val rules: StateFlow<List<TftTriggerRule>> = repository.rulesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, TftPresets.defaultRules())

    val telemetry: StateFlow<VisionTelemetry> = TftAutomationStateHolder.telemetry

    val installedTftPackage: StateFlow<String?> = MutableStateFlow(findInstalledTftPackage(application))

    init {
        refreshPermissions()

        viewModelScope.launch {
            settings.collectLatest { current ->
                TftAutomationStateHolder.updateSettings(current)
            }
        }

        viewModelScope.launch {
            rules.collectLatest { current ->
                TftAutomationStateHolder.updateRules(current)
            }
        }

        viewModelScope.launch {
            TftAccessibilityService.isConnected.collectLatest {
                refreshPermissions()
            }
        }

        // Listen for crosshair calibration saves from the floating picker
        TftAutomationStateHolder.onCoordinateCalibrated = { ruleId, xNorm, yNorm, colorInt ->
            viewModelScope.launch {
                val currentRules = rules.value
                val updated = if (ruleId != null && currentRules.any { it.id == ruleId }) {
                    currentRules.map { r ->
                        if (r.id == ruleId) {
                            r.copy(xNorm = xNorm, yNorm = yNorm, targetColorInt = colorInt)
                        } else r
                    }
                } else {
                    currentRules + TftTriggerRule(
                        id = "custom_${UUID.randomUUID().toString().take(6)}",
                        name = "Điểm chấm mới",
                        description = "Điểm chạm tùy chỉnh từ tâm ngắm nổi.",
                        phaseTag = "Tuỳ chỉnh",
                        enabled = true,
                        type = TriggerType.COLOR_MATCH,
                        xNorm = xNorm,
                        yNorm = yNorm,
                        targetColorInt = colorInt,
                        colorTolerance = 45,
                        cooldownSec = 5,
                        requiresLandscape = true
                    )
                }
                repository.saveRules(updated)
            }
        }
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        val a11y = TftAccessibilityService.isEnabledInSettings(ctx)
        val overlay = Settings.canDrawOverlays(ctx)
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        _permissions.value = PermissionStatus(
            accessibilityEnabled = a11y,
            overlayEnabled = overlay,
            notificationsEnabled = notif
        )
    }

    fun selectPresetMode(mode: TftPresetMode) {
        viewModelScope.launch {
            val nextSettings = settings.value.copy(presetMode = mode)
            repository.saveSettings(nextSettings)
            val updatedRules = TftPresets.applyPresetMode(mode, rules.value)
            repository.saveRules(updatedRules)
            TftAutomationStateHolder.addLog("Đã chuyển chế độ: ${mode.title}")
        }
    }

    fun updateSettings(transform: (AutomationSettings) -> AutomationSettings) {
        viewModelScope.launch {
            repository.saveSettings(transform(settings.value))
        }
    }

    fun toggleRuleEnabled(ruleId: String) {
        viewModelScope.launch {
            val updated = rules.value.map {
                if (it.id == ruleId) it.copy(enabled = !it.enabled) else it
            }
            repository.saveRules(updated)
        }
    }

    fun upsertRule(rule: TftTriggerRule) {
        viewModelScope.launch {
            val list = rules.value
            val updated = if (list.any { it.id == rule.id }) {
                list.map { if (it.id == rule.id) rule else it }
            } else {
                list + rule
            }
            repository.saveRules(updated)
        }
    }

    fun deleteRule(ruleId: String) {
        viewModelScope.launch {
            val updated = rules.value.filterNot { it.id == ruleId }
            repository.saveRules(updated)
        }
    }

    fun resetDefaultRules() {
        viewModelScope.launch {
            val defaults = TftPresets.applyPresetMode(
                settings.value.presetMode,
                TftPresets.defaultRules()
            )
            repository.saveRules(defaults)
            TftAutomationStateHolder.addLog("Đã khôi phục bộ điểm chạm TFT mặc định.")
        }
    }

    fun startVisionService(resultCode: Int, resultData: Intent) {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, ScreenVisionService::class.java).apply {
            action = ScreenVisionService.ACTION_START_VISION
            putExtra(ScreenVisionService.EXTRA_RESULT_CODE, resultCode)
            putExtra(ScreenVisionService.EXTRA_RESULT_DATA, resultData)
        }
        runCatching { ContextCompat.startForegroundService(ctx, intent) }
    }

    fun toggleBotActive() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, ScreenVisionService::class.java).apply {
            action = ScreenVisionService.ACTION_TOGGLE_BOT
        }
        runCatching { ctx.startService(intent) }
    }

    fun stopVisionService() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, ScreenVisionService::class.java).apply {
            action = ScreenVisionService.ACTION_STOP_SERVICE
        }
        runCatching { ctx.startService(intent) }
    }

    fun openCrosshairPicker(ruleId: String? = null) {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, ScreenVisionService::class.java).apply {
            action = ScreenVisionService.ACTION_START_PICKER
            putExtra(ScreenVisionService.EXTRA_TARGET_RULE_ID, ruleId)
        }
        runCatching { ctx.startService(intent) }
    }

    fun createEmptyCustomRule(): TftTriggerRule {
        return TftTriggerRule(
            id = "custom_${UUID.randomUUID().toString().take(6)}",
            name = "Nút TFT tuỳ chỉnh",
            description = "Chạm khi màu tại vị trí này khớp mẫu đã lưu.",
            phaseTag = "Tuỳ chỉnh",
            enabled = true,
            type = TriggerType.COLOR_MATCH,
            xNorm = 0.50f,
            yNorm = 0.50f,
            targetColorInt = Color.rgb(0, 229, 255),
            colorTolerance = 45,
            cooldownSec = 5,
            requiresLandscape = true
        )
    }

    fun buildAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    fun buildOverlaySettingsIntent(): Intent {
        val pkg = getApplication<Application>().packageName
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$pkg")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    fun buildAppDetailsSettingsIntent(): Intent {
        val pkg = getApplication<Application>().packageName
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$pkg")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    fun launchTftGame(): Boolean {
        val ctx = getApplication<Application>()
        val pkg = findInstalledTftPackage(ctx) ?: return false
        val launchIntent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launchIntent)
        return true
    }

    private fun findInstalledTftPackage(context: Context): String? {
        val candidates = listOf(
            "com.riotgames.league.teamfighttacticsvn",
            "com.riotgames.league.teamfighttactics",
            "com.riotgames.league.teamfighttactics.tw",
            "com.riotgames.league.teamfighttactics.jp"
        )
        val pm = context.packageManager
        return candidates.firstOrNull { pkg ->
            pm.getLaunchIntentForPackage(pkg) != null
        }
    }

    override fun onCleared() {
        TftAutomationStateHolder.onCoordinateCalibrated = null
        super.onCleared()
    }
}
