package com.pokerassistant.domain

import com.pokerassistant.share.sharedGameOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimedLevelsTest {
    private val minute = 60_000L
    private val start = 1_000_000L
    private fun Outcome.ok() = (this as Outcome.Ok).game
    private fun game(settings: Settings = Settings(minutesPerLevel = 15)) = newGame(listOf("A", "B", "C"), settings, start).ok()
    private fun Game.level() = settings.levelIndexAt(handNumber)

    @Test
    fun blindsRiseOnTheFirstHandAfterTheTimeAndByOneLevelOnly() {
        val g = game().finishHand(now = start + 14 * minute).ok()
        assertEquals(0, g.level())
        assertEquals(minute, g.msUntilNextLevel(start + 14 * minute))
        assertNull(g.settings.handsUntilNextLevel(g.handNumber))
        val up = g.finishHand(now = start + 500 * minute).ok()
        assertEquals(1, up.level())
        assertEquals(g.settings.levels[1], up.settings.levelAt(up.handNumber))
        assertEquals(15 * minute, up.msUntilNextLevel(start + 500 * minute))
        assertEquals(0, up.undo().ok().level())
    }

    @Test
    fun pauseStopsTheClockAndTheNextHandRestartsIt() {
        val paused = game().togglePause(start + 5 * minute)
        assertEquals(10 * minute, paused.msUntilNextLevel(start + 60 * minute))
        assertEquals(10 * minute, paused.togglePause(start + 60 * minute).msUntilNextLevel(start + 60 * minute))
        val next = paused.finishHand(now = start + 60 * minute).ok()
        assertEquals(0L, next.pausedAt)
        assertEquals(0, next.level())
    }

    @Test
    fun switchingBetweenHandsAndTimeKeepsTheLevel() {
        val hands = game(Settings(handsPerLevel = 1)).finishHand().ok().finishHand().ok()
        val timed = hands.withSettings(hands.settings.copy(minutesPerLevel = 10), start).ok()
        assertEquals(2, timed.level())
        assertEquals(10 * minute, timed.msUntilNextLevel(start))
        val up = timed.finishHand(now = start + 10 * minute).ok()
        assertEquals(3, up.level())
        // The settings form does not know the levels gained on the clock.
        val longer = up.withSettings(up.settings.copy(minutesPerLevel = 20, timedLevels = 0), start + 11 * minute).ok()
        assertEquals(3, longer.level())
        assertEquals(19 * minute, longer.msUntilNextLevel(start + 11 * minute))
        assertEquals(3, longer.withSettings(longer.settings.copy(minutesPerLevel = 0, timedLevels = 0)).ok().level())
    }

    @Test
    fun guestWithAnotherClockSeesTheSameTimeLeft() {
        val shared = sharedGameOf(game(), now = start + 5 * minute)
        assertEquals(10 * minute, shared.view!!.msLeft)
        val guestNow = 42 * minute
        assertEquals(10 * minute, shared.gameAt(guestNow)!!.msUntilNextLevel(guestNow))
    }
}
