package com.example.model

enum class TftPresetMode(
    val title: String,
    val subtitle: String
) {
    COMBO_1M_XP_30S_SHOP(
        title = "Tổ hợp: 1p Mua XP • 30s Cửa hàng",
        subtitle = "Tự nhận/chơi lại trận; cứ 60s bấm Mua XP 1 lần, cứ 30s mở Cửa hàng mua 1 tướng."
    ),
    PASS_XP_AFK(
        title = "Farm XP Vé Sự Kiện",
        subtitle = "Tự tìm trận, chấp nhận, bấm tiếp tục và giữ hoạt động trong trận."
    ),
    SURVIVAL_BUY(
        title = "Treo Máy Mua Tướng",
        subtitle = "Tự nhận trận, mua XP và nhiều ô tướng cửa hàng định kỳ để trụ hạng lâu hơn."
    ),
    QUEUE_ONLY(
        title = "Chỉ Tự Nhận Trận",
        subtitle = "Chỉ tự bấm Chấp nhận khi tìm thấy trận, sau đó tạm dừng khi vào game."
    )
}

enum class TriggerType(val label: String) {
    COLOR_MATCH("Nhận diện màu"),
    PERIODIC_TAP("Chạm định kỳ")
}

data class TftTriggerRule(
    val id: String,
    val name: String,
    val description: String,
    val phaseTag: String,
    val enabled: Boolean,
    val type: TriggerType,
    val xNorm: Float,
    val yNorm: Float,
    val targetColorInt: Int,
    val colorTolerance: Int = 45,
    val cooldownSec: Int = 6,
    val requiresLandscape: Boolean = true
)

data class AutomationSettings(
    val presetMode: TftPresetMode = TftPresetMode.COMBO_1M_XP_30S_SHOP,
    val scanIntervalMs: Long = 900L,
    val jitterDp: Int = 8,
    val randomDelayMs: Int = 250,
    val keepScreenOn: Boolean = true,
    val autoStopMatches: Int = 0
)

data class AutomationLogEntry(
    val id: Long,
    val timestamp: String,
    val message: String,
    val isAction: Boolean
)

data class VisionTelemetry(
    val isVisionRunning: Boolean = false,
    val isBotActive: Boolean = false,
    val isOverlayShowing: Boolean = false,
    val isLandscapeDetected: Boolean = false,
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val currentPhaseLabel: String = "Đang chờ khởi động",
    val matchesCompleted: Int = 0,
    val acceptsClicked: Int = 0,
    val totalTaps: Int = 0,
    val uptimeSeconds: Long = 0L,
    val lastMatchedRuleName: String? = null,
    val lastSampledHex: String? = null,
    val logs: List<AutomationLogEntry> = emptyList()
)
