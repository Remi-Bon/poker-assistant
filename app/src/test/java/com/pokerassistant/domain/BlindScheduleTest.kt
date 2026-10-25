package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlindScheduleTest {
    private val levels = BlindLevels.generate(100, 5)
    private val settings = Settings(handsPerLevel = 8, levels = levels)

    @Test
    fun generateStartingAt100ReturnsFiveLevels() {
        val l = BlindLevels.generate(100, 5)
        assertEquals(listOf(100L, 150L, 250L, 350L, 500L), l.map { it.bigBlind })
        assertEquals(listOf(50L, 75L, 125L, 175L, 250L), l.map { it.smallBlind })
    }

    @Test
    fun generateStartingAt20UsesChipFriendlySteps() {
        assertEquals(listOf(20L, 30L, 50L, 70L, 100L, 150L), BlindLevels.generate(20, 6).map { it.bigBlind })
    }

    @Test
    fun generateIsStrictlyIncreasingNeverBelow10AndKeepsOddStartExact() {
        val l = BlindLevels.generate(3, 6).map { it.bigBlind }
        assertEquals(3L, l.first())
        assertEquals(l.sorted().distinct(), l)
        assertEquals(true, l.drop(1).all { it >= 10 })
    }

    @Test
    fun generateRoundsLargeValuesWithHalfStepsOfTheirMagnitude() {
        val big = BlindLevels.generate(1000, 4).map { it.bigBlind }
        assertEquals(listOf(1000L, 1500L, 2500L, 3500L), big)
    }

    @Test
    fun levelRisesAfterNCompletedHands() {
        assertEquals(levels[0], settings.levelAt(8))
        assertEquals(levels[1], settings.levelAt(9))
    }

    @Test
    fun levelStaysOnLastLevel() {
        assertEquals(levels.last(), settings.levelAt(10_000))
        assertNull(settings.nextLevelAt(10_000))
    }

    @Test
    fun nextLevelAtReturnsFollowingLevel() {
        assertEquals(levels[1], settings.nextLevelAt(1))
    }

    @Test
    fun escalationDisabledKeepsFirstLevel() {
        val s = settings.copy(escalationEnabled = false)
        assertEquals(levels[0], s.levelAt(100))
        assertNull(s.nextLevelAt(100))
        assertNull(s.handsUntilNextLevel(1))
    }

    @Test
    fun handsUntilNextLevelCountsDown() {
        assertEquals(8, settings.handsUntilNextLevel(1))
        assertEquals(1, settings.handsUntilNextLevel(8))
        assertEquals(8, settings.handsUntilNextLevel(9))
    }

    @Test
    fun levelIndexAtCountsPositionEvenWithRepeatedLevels() {
        val same = BlindLevel(50, 100)
        val s = Settings(handsPerLevel = 2, levels = listOf(same, same, BlindLevel(100, 200)))
        assertEquals(0, s.levelIndexAt(2))
        assertEquals(1, s.levelIndexAt(3))
        assertEquals(2, s.levelIndexAt(10_000))
        assertEquals(0, s.copy(escalationEnabled = false).levelIndexAt(10_000))
    }

    @Test
    fun handsUntilNextLevelNullAtLastLevel() {
        assertNull(settings.handsUntilNextLevel(10_000))
    }
}
