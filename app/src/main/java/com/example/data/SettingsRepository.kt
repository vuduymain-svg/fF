package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AutomationSettings
import com.example.model.TftPresetMode
import com.example.model.TftTriggerRule
import com.example.model.TriggerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.tftDataStore: DataStore<Preferences> by preferencesDataStore(name = "tft_auto_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PRESET_MODE = stringPreferencesKey("preset_mode")
        val SCAN_INTERVAL_MS = longPreferencesKey("scan_interval_ms")
        val JITTER_DP = intPreferencesKey("jitter_dp")
        val RANDOM_DELAY_MS = intPreferencesKey("random_delay_ms")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_STOP_MATCHES = intPreferencesKey("auto_stop_matches")
        val RULES_JSON = stringPreferencesKey("rules_json")
        val RULES_VERSION = intPreferencesKey("rules_schema_version")
    }

    val settingsFlow: Flow<AutomationSettings> = context.tftDataStore.data.map { prefs ->
        val modeName = prefs[Keys.PRESET_MODE] ?: TftPresetMode.COMBO_1M_XP_30S_SHOP.name
        val mode = runCatching { TftPresetMode.valueOf(modeName) }
            .getOrDefault(TftPresetMode.COMBO_1M_XP_30S_SHOP)

        AutomationSettings(
            presetMode = mode,
            scanIntervalMs = prefs[Keys.SCAN_INTERVAL_MS] ?: 900L,
            jitterDp = prefs[Keys.JITTER_DP] ?: 8,
            randomDelayMs = prefs[Keys.RANDOM_DELAY_MS] ?: 250,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            autoStopMatches = prefs[Keys.AUTO_STOP_MATCHES] ?: 0
        )
    }

    val rulesFlow: Flow<List<TftTriggerRule>> = context.tftDataStore.data.map { prefs ->
        val savedVersion = prefs[Keys.RULES_VERSION] ?: 1
        val raw = prefs[Keys.RULES_JSON]
        if (raw.isNullOrBlank() || savedVersion < CURRENT_RULES_VERSION) {
            val customOnly = if (!raw.isNullOrBlank()) {
                decodeRules(raw).filter { it.id.startsWith("custom_") }
            } else {
                emptyList()
            }
            val modeName = prefs[Keys.PRESET_MODE] ?: TftPresetMode.COMBO_1M_XP_30S_SHOP.name
            val mode = runCatching { TftPresetMode.valueOf(modeName) }
                .getOrDefault(TftPresetMode.COMBO_1M_XP_30S_SHOP)
            TftPresets.applyPresetMode(mode, TftPresets.defaultRules()) + customOnly
        } else {
            decodeRules(raw).ifEmpty { TftPresets.applyPresetMode(TftPresetMode.COMBO_1M_XP_30S_SHOP, TftPresets.defaultRules()) }
        }
    }

    suspend fun saveSettings(settings: AutomationSettings) {
        context.tftDataStore.edit { prefs ->
            prefs[Keys.PRESET_MODE] = settings.presetMode.name
            prefs[Keys.SCAN_INTERVAL_MS] = settings.scanIntervalMs
            prefs[Keys.JITTER_DP] = settings.jitterDp
            prefs[Keys.RANDOM_DELAY_MS] = settings.randomDelayMs
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.AUTO_STOP_MATCHES] = settings.autoStopMatches
        }
    }

    suspend fun saveRules(rules: List<TftTriggerRule>) {
        context.tftDataStore.edit { prefs ->
            prefs[Keys.RULES_JSON] = encodeRules(rules)
            prefs[Keys.RULES_VERSION] = CURRENT_RULES_VERSION
        }
    }

    private fun encodeRules(rules: List<TftTriggerRule>): String {
        val arr = JSONArray()
        rules.forEach { rule ->
            arr.put(JSONObject().apply {
                put("id", rule.id)
                put("name", rule.name)
                put("description", rule.description)
                put("phaseTag", rule.phaseTag)
                put("enabled", rule.enabled)
                put("type", rule.type.name)
                put("xNorm", rule.xNorm.toDouble())
                put("yNorm", rule.yNorm.toDouble())
                put("targetColorInt", rule.targetColorInt)
                put("colorTolerance", rule.colorTolerance)
                put("cooldownSec", rule.cooldownSec)
                put("requiresLandscape", rule.requiresLandscape)
            })
        }
        return arr.toString()
    }

    private fun decodeRules(raw: String): List<TftTriggerRule> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val typeName = obj.optString("type", TriggerType.COLOR_MATCH.name)
                    val type = runCatching { TriggerType.valueOf(typeName) }
                        .getOrDefault(TriggerType.COLOR_MATCH)
                    add(
                        TftTriggerRule(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            description = obj.optString("description", ""),
                            phaseTag = obj.optString("phaseTag", "Tuỳ chỉnh"),
                            enabled = obj.optBoolean("enabled", true),
                            type = type,
                            xNorm = obj.getDouble("xNorm").toFloat().coerceIn(0f, 1f),
                            yNorm = obj.getDouble("yNorm").toFloat().coerceIn(0f, 1f),
                            targetColorInt = obj.getInt("targetColorInt"),
                            colorTolerance = obj.optInt("colorTolerance", 45),
                            cooldownSec = obj.optInt("cooldownSec", 6),
                            requiresLandscape = obj.optBoolean("requiresLandscape", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val CURRENT_RULES_VERSION = 3
    }
}
