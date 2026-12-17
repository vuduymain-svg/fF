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
    fun `survival buy preset enables all default rules`() {
        val updated = TftPresets.applyPresetMode(
            TftPresetMode.SURVIVAL_BUY,
            TftPresets.defaultRules()
        )
        assertTrue(updated.all { it.enabled })
    }
}
