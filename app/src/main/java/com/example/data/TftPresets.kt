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
            yNorm = 0.78f,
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
            description = "Chạm Lõi ở giữa màn hình để không bị đứng khi mở chọn Lõi.",
            phaseTag = "Trong trận",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.50f,
            yNorm = 0.52f,
            targetColorInt = 0xFFD4AF37.toInt(),
            colorTolerance = 55,
            cooldownSec = 22,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "buy_xp",
            name = "Mua XP (Góc dưới trái)",
            description = "Bấm nút Mua XP hình tròn ở góc dưới bên trái màn hình.",
            phaseTag = "Trong trận",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.09f,
            yNorm = 0.87f,
            targetColorInt = 0xFF3A4652.toInt(),
            colorTolerance = 50,
            cooldownSec = 14,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "open_shop",
            name = "Mở Cửa hàng (Nút Vàng)",
            description = "Bấm biểu tượng túi vàng góc dưới bên phải để mở thanh tướng trên cùng.",
            phaseTag = "Trong trận",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.94f,
            yNorm = 0.88f,
            targetColorInt = 0xFFB08428.toInt(),
            colorTolerance = 50,
            cooldownSec = 18,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "buy_shop_1",
            name = "Mua tướng ô 1 (Trên)",
            description = "Mua thẻ tướng đầu tiên trên thanh cửa hàng phía trên.",
            phaseTag = "Cửa hàng",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.36f,
            yNorm = 0.18f,
            targetColorInt = 0xFFB49146.toInt(),
            colorTolerance = 60,
            cooldownSec = 8,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "buy_shop_2",
            name = "Mua tướng ô 2 (Trên)",
            description = "Mua thẻ tướng thứ 2 trên thanh cửa hàng phía trên.",
            phaseTag = "Cửa hàng",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.50f,
            yNorm = 0.18f,
            targetColorInt = 0xFFB49146.toInt(),
            colorTolerance = 60,
            cooldownSec = 10,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "buy_shop_3",
            name = "Mua tướng ô 3 (Trên)",
            description = "Mua thẻ tướng thứ 3 trên thanh cửa hàng phía trên.",
            phaseTag = "Cửa hàng",
            enabled = true,
            type = TriggerType.PERIODIC_TAP,
            xNorm = 0.63f,
            yNorm = 0.18f,
            targetColorInt = 0xFFB49146.toInt(),
            colorTolerance = 60,
            cooldownSec = 12,
            requiresLandscape = true
        ),
        TftTriggerRule(
            id = "reroll_shop",
            name = "Đổi lại (Reroll)",
            description = "Bấm nút Đổi lại màu vàng ở bên phải khi cửa hàng đang mở.",
            phaseTag = "Cửa hàng",
            enabled = false,
            type = TriggerType.COLOR_MATCH,
            xNorm = 0.94f,
            yNorm = 0.69f,
            targetColorInt = 0xFFB88B28.toInt(),
            colorTolerance = 45,
            cooldownSec = 15,
            requiresLandscape = true
        )
    )

    fun applyPresetMode(
        mode: TftPresetMode,
        currentRules: List<TftTriggerRule>
    ): List<TftTriggerRule> {
        return currentRules.map { rule ->
            when (mode) {
                TftPresetMode.COMBO_1M_XP_30S_SHOP -> {
                    val enabled = rule.id in setOf(
                        "accept_match",
                        "find_match",
                        "continue_endgame",
                        "augment_center",
                        "buy_xp",
                        "open_shop",
                        "buy_shop_1"
                    )
                    val cooldown = when (rule.id) {
                        "buy_xp" -> 60
                        "open_shop", "buy_shop_1" -> 30
                        else -> rule.cooldownSec
                    }
                    rule.copy(enabled = enabled, cooldownSec = cooldown)
                }
                TftPresetMode.PASS_XP_AFK -> rule.copy(
                    enabled = rule.id in setOf(
                        "accept_match", "find_match", "continue_endgame", "augment_center", "buy_xp"
                    )
                )
                TftPresetMode.SURVIVAL_BUY -> rule.copy(
                    enabled = rule.id != "reroll_shop",
                    cooldownSec = when (rule.id) {
                        "buy_xp" -> 14
                        "open_shop" -> 18
                        "buy_shop_1" -> 8
                        else -> rule.cooldownSec
                    }
                )
                TftPresetMode.QUEUE_ONLY -> rule.copy(
                    enabled = rule.id == "accept_match"
                )
            }
        }
    }
}
