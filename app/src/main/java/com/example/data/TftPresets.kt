package com.example.data

import com.example.model.TftPresetMode
import com.example.model.TftTriggerRule
import com.example.model.TriggerType

object TftPresets {

    fun defaultRules(): List<TftTriggerRule> = listOf(
        TftTriggerRule(
            id = "accept_match",
            name = "Chấp nhận trận",
            description = "Phát hiện nút Chấp nhận màu xanh ngọc khi tìm thấy trận TFT.",
            phaseTag = "Ghép trận",
            enabled = true,
            type = TriggerType.COLOR_MATCH,
            xNorm = 0.50f,
            yNorm = 0.77f,
            targetColorInt = 0xFF1AB8B8.toInt(),
            colorTolerance = 50,
            cooldownSec = 4,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "find_match",
            name = "Tìm trận / Chơi lại",
            description = "Nhấn nút Tìm trận ở sảnh chờ hoặc Chơi lại sau khi hết trận.",
            phaseTag = "Sảnh chờ",
            enabled = true,
            type = TriggerType.COLOR_MATCH,
            xNorm = 0.84f,
            yNorm = 0.90f,
            targetColorInt = 0xFF148F99.toInt(),
            colorTolerance = 52,
            cooldownSec = 6,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "continue_endgame",
            name = "Tiếp tục kết thúc",
            description = "Nhấn nút Tiếp tục / Thoát khi kết thúc ván hoặc bị loại.",
            phaseTag = "Kết thúc",
            enabled = true,
            type = TriggerType.COLOR_MATCH,
            xNorm = 0.50f,
            yNorm = 0.88f,
            targetColorInt = 0xFF1898A3.toInt(),
            colorTolerance = 52,
            cooldownSec = 5,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "augment_center",
            name = "Chọn Lõi công nghệ",
            description = "Chạm vùng Lõi ở giữa màn hình để không bị treo khi xuất hiện Lõi.",
            phaseTag = "Trong trận",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.50f,
            yNorm = 0.54f,
            targetColorInt = 0xFFD4AF37.toInt(),
            colorTolerance = 55,
            cooldownSec = 20,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "buy_xp",
            name = "Mua XP lên cấp",
            description = "Định kỳ bấm nút Mua XP ở góc dưới bên trái cửa hàng.",
            phaseTag = "Trong trận",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.14f,
            yNorm = 0.85f,
            targetColorInt = 0xFF2176AE.toInt(),
            colorTolerance = 50,
            cooldownSec = 14,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "buy_shop_1",
            name = "Mua tướng ô 1",
            description = "Tự động mua thẻ tướng đầu tiên trong cửa hàng khi đủ vàng.",
            phaseTag = "Trong trận",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.31f,
            yNorm = 0.91f,
            targetColorInt = 0xFFB49146.toInt(),
            colorTolerance = 60,
            cooldownSec = 9,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "buy_shop_2",
            name = "Mua tướng ô 2",
            description = "Tự động mua thẻ tướng thứ hai trong cửa hàng.",
            phaseTag = "Trong trận",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.45f,
            yNorm = 0.91f,
            targetColorInt = 0xFFB49146.toInt(),
            colorTolerance = 60,
            cooldownSec = 11,
            requiresLandscape = true
        )
    )

    fun applyPresetMode(
        mode: TftPresetMode,
        currentRules: List<TftTriggerRule>
    ): List<TftTriggerRule> {
        return currentRules.map { rule ->
            val enabled = when (mode) {
                TftPresetMode.PASS_XP_AFK -> rule.id in setOf(
                    "accept_match", "find_match", "continue_endgame", "augment_center", "buy_xp"
                )
                TftPresetMode.SURVIVAL_BUY -> true
                TftPresetMode.QUEUE_ONLY -> rule.id == "accept_match"
            }
            rule.copy(enabled = enabled)
        }
    }
}
