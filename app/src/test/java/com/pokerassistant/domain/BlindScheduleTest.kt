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
    fun levelKeepsGrowingPastLastLevel() {
        assertEquals(levels.last(), settings.levelAt(40))
        assertEquals(BlindLevel(375, 750), settings.levelAt(41))
        assertEquals(BlindLevel(500, 1000), settings.levelAt(49))
        assertEquals(BlindLevel(500, 1000), settings.nextLevelAt(41))
        assertEquals(1, settings.handsUntilNextLevel(48))
    }

    @Test
    fun scaledToChipsReachesTenthOfAllChipsAtLastLevel() {
        val s = Settings(startingStack = 1000).scaledToChips(10) // 10000 chips -> last big blind ~1000
        assertEquals(20L, s.levels.first().bigBlind)
        assertEquals(12, s.levels.size)
        assertEquals(1000.0, s.levels.last().bigBlind.toDouble(), 100.0)
    }

    @Test
    fun scaledToChipsGrowsFasterWithMoreChipsAndKeepsGrowthForExtension() {
        val few = Settings(startingStack = 1000).scaledToChips(2)
        val many = Settings(startingStack = 1000).scaledToChips(10)
        assertEquals(true, many.growth > few.growth)
        assertEquals(true, many.levelAt(12 * 8 + 1).bigBlind > many.levels.last().bigBlind)
    }

    @Test
    fun fixedIncrementAddsSameAmountEveryLevelAndIgnoresChipScaling() {
        val s = Settings(handsPerLevel = 8, levels = BlindLevels.generate(100, 5), fixedIncrement = 500)
        assertEquals(BlindLevel(50, 100), s.levelAt(8))
        assertEquals(BlindLevel(300, 600), s.levelAt(9))
        assertEquals(BlindLevel(2300, 4600), s.levelAt(80))
        assertEquals(s, s.scaledToChips(10))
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
        assertEquals(2, s.levelIndexAt(5))
        assertEquals(0, s.copy(escalationEnabled = false).levelIndexAt(10_000))
    }

    @Test
    fun extremeSettingsNeitherCrashNorOverflow() {
        val huge = Settings(handsPerLevel = Int.MAX_VALUE)
        (1..3).forEach { assertEquals(huge.levels[1], huge.nextLevelAt(it)) }
        val fast = Settings(handsPerLevel = 1)
        val bigs = (1..500).map { fast.levelAt(it).bigBlind }
        assertEquals(bigs.sorted().distinct(), bigs)
    }
}
