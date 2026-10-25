package com.pokerassistant.ui.setup

import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.BlindLevels
import com.pokerassistant.domain.Settings
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsFormStateTest {
    private val custom = Settings(
        startingStack = 300, handsPerLevel = 3, levels = listOf(BlindLevel(5, 10), BlindLevel(10, 20)),
    )

    @Test
    fun unchangedFormKeepsExistingSettingsAndLevels() {
        assertEquals(custom, SettingsFormState.from(custom).toSettings())
        assertEquals(Settings(), SettingsFormState.from(Settings()).toSettings())
    }

    @Test
    fun changedBigBlindRegeneratesLevels() {
        val form = SettingsFormState.from(custom).apply { startBigBlind = "30" }
        assertEquals(BlindLevels.generate(30, 12), form.toSettings().levels)
    }

    @Test
    fun hugeHandsPerLevelIsClampedInsteadOfOverflowing() {
        val form = SettingsFormState.from(custom).apply { handsPerLevel = "4294967297" }
        assertEquals(Int.MAX_VALUE, form.toSettings().handsPerLevel)
    }

    @Test
    fun escalationOffIgnoresUnusableHiddenFields() {
        val form = SettingsFormState.from(custom).apply { escalation = false; handsPerLevel = ""; startBigBlind = "x" }
        assertEquals(emptyList<Int>(), form.errors(showStartingStack = true))
        assertEquals(custom.copy(escalationEnabled = false), form.toSettings())
    }
}
