package com.example

import com.example.data.TftPresets
import com.example.model.TftPresetMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TftPresetsTest {

    @Test
    fun `defaultRules have normalized coordinates within 0 to 1`() {
        val rules = TftPresets.defaultRules()
        assertTrue(rules.isNotEmpty())
        rules.forEach { rule ->
            assertTrue("xNorm out of range for ${rule.id}", rule.xNorm in 0f..1f)
            assertTrue("yNorm out of range for ${rule.id}", rule.yNorm in 0f..1f)
        }
    }

    @Test
    fun `queue only preset enables only accept_match`() {
        val updated = TftPresets.applyPresetMode(
            TftPresetMode.QUEUE_ONLY,
            TftPresets.defaultRules()
        )
        val enabledIds = updated.filter { it.enabled }.map { it.id }
        assertEquals(listOf("accept_match"), enabledIds)
    }

    @Test
    fun `survival buy preset enables shop and buy xp while keeping reroll optional`() {
        val updated = TftPresets.applyPresetMode(
            TftPresetMode.SURVIVAL_BUY,
            TftPresets.defaultRules()
        )
        val enabledIds = updated.filter { it.enabled }.map { it.id }.toSet()
        assertTrue("buy_xp" in enabledIds)
        assertTrue("buy_shop_1" in enabledIds)
        assertTrue("reroll_shop" !in enabledIds)
    }

    @Test
    fun `combo preset sets 60s buy xp and 30s open shop and buy 1 champion`() {
        val updated = TftPresets.applyPresetMode(
            TftPresetMode.COMBO_1M_XP_30S_SHOP,
            TftPresets.defaultRules()
        ).associateBy { it.id }

        assertTrue(updated["buy_xp"]!!.enabled)
        assertEquals(60, updated["buy_xp"]!!.cooldownSec)
        assertTrue(updated["open_shop"]!!.enabled)
        assertEquals(30, updated["open_shop"]!!.cooldownSec)
        assertTrue(updated["buy_shop_1"]!!.enabled)
        assertEquals(30, updated["buy_shop_1"]!!.cooldownSec)
        assertTrue(!updated["buy_shop_2"]!!.enabled)
    }
}
