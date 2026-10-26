package com.pokerassistant.ui.setup

import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.R
import com.pokerassistant.domain.BlindLevels
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.levelAt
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
    fun escalationOffIgnoresUnusableHandsPerLevelButChecksBigBlind() {
        val form = SettingsFormState.from(custom).apply { mode = BlindMode.OFF; handsPerLevel = "" }
        assertEquals(emptyList<Int>(), form.errors(showStartingStack = true))
        assertEquals(custom.copy(escalationEnabled = false), form.toSettings())
        form.startBigBlind = "0"
        assertEquals(listOf(R.string.error_big_blind_not_positive), form.errors(showStartingStack = true))
    }

    @Test
    fun escalationOffWithBigBlind50PlaysFixed25And50() {
        val s = SettingsFormState.from(Settings()).apply { mode = BlindMode.OFF; startBigBlind = "50" }.toSettings()
        assertEquals(50L, s.levels.first().bigBlind)
        assertEquals(BlindLevel(25, 50), s.levelAt(1))
        assertEquals(BlindLevel(25, 50), s.levelAt(10_000))
    }
}
