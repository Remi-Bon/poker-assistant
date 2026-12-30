package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoSettingsTest {
    private fun game(vararg names: String, settings: Settings = Settings()): Game =
        (newGame(names.toList(), settings) as Outcome.Ok).game

    private fun Outcome.game() = (this as Outcome.Ok).game

    private fun Game.win(winner: String, loser: String, amount: Long = 100) = finishHand(
        HandResult(
            mapOf(players.first { it.name == winner }.id to amount),
            mapOf(players.first { it.name == loser }.id to amount),
        ),
    ).game()

    @Test
    fun undoRestoresStacksRolesAndHandNumber() {
        val before = game("A", "B", "C")
        val after = before.win("A", "B", 300)
        assertEquals(before, after.undo().game())
    }

    @Test
    fun undoAcrossLevelBoundaryRestoresLevel() {
        val settings = Settings(handsPerLevel = 2)
        val g = game("A", "B", "C", settings = settings).finishHand().game().finishHand().game()
        assertEquals(settings.levels[1], g.settings.levelAt(g.handNumber))
        val undone = g.undo().game()
        assertEquals(settings.levels[0], undone.settings.levelAt(undone.handNumber))
    }

    @Test
    fun undoAfterGameOverReopensTheGame() {
        val start = game("A", "B")
        val over = start.win("A", "B", 1000)
        assertEquals("A", over.winner?.name)
        val undone = over.undo().game()
        assertNull(undone.winner)
        assertEquals(start, undone)
    }

    @Test
    fun undoWithNothingRejected() {
        assertEquals(Outcome.Rejected(listOf(GameError.NOTHING_TO_UNDO)), game("A", "B", "C").undo())
    }

    @Test
    fun canUndoMultipleHandsOneByOne() {
        val g0 = game("A", "B", "C")
        val g1 = g0.win("A", "B")
        val g2 = g1.win("B", "C")
        val g3 = g2.win("C", "A")
        val u2 = g3.undo().game()
        assertEquals(g2, u2)
        val u1 = u2.undo().game()
        assertEquals(g1, u1)
        val u0 = u1.undo().game()
        assertEquals(g0, u0)
        assertEquals(Outcome.Rejected(listOf(GameError.NOTHING_TO_UNDO)), u0.undo())
    }

    @Test
    fun settingsCanBeChangedMidGameButNotStartingStack() {
        val g = game("A", "B", "C").win("A", "B")
        val changed = g.settings.copy(handsPerLevel = 3, chipTrackingEnabled = false)
        assertEquals(g.copy(settings = changed), g.withSettings(changed).game())
        assertEquals(
            Outcome.Rejected(listOf(GameError.STARTING_STACK_LOCKED)),
            g.withSettings(g.settings.copy(startingStack = 2000)),
        )
    }

    private fun atHand30() = game("A", "B", "C").copy(handNumber = 30) // 8 hands per level: level 4, its 6th hand

    private fun Game.big(hand: Int) = settings.levelAt(hand).bigBlind

    @Test
    fun changingHandsPerLevelKeepsTheCurrentBlinds() {
        val g = atHand30()
        listOf(1, 4, 16).forEach { n ->
            val c = g.withSettings(g.settings.copy(handsPerLevel = n)).game()
            assertEquals("$n", g.big(30), c.big(30))
            assertEquals("$n", 3, c.settings.levelIndexAt(30))
        }
        val shorter = g.withSettings(g.settings.copy(handsPerLevel = 4)).game()
        assertEquals(1, shorter.settings.handsUntilNextLevel(30))
        assertEquals(g.settings.levels[4], shorter.settings.levelAt(31))
        val longer = g.withSettings(g.settings.copy(handsPerLevel = 16)).game()
        assertEquals(11, longer.settings.handsUntilNextLevel(30))
    }

    @Test
    fun changingBlindModeContinuesFromTheCurrentBlinds() {
        val g = atHand30()
        val now = g.big(30)
        val off = g.withSettings(g.settings.copy(escalationEnabled = false)).game()
        assertEquals(now, off.big(30))
        assertEquals(now, off.big(300))
        val on = off.copy(handNumber = 50).let { it.withSettings(it.settings.copy(escalationEnabled = true)).game() }
        assertEquals(now, on.big(50))
        assertEquals(g.settings.levels[4], on.settings.levelAt(58))
        val fixed = g.withSettings(g.settings.copy(fixedIncrement = 100)).game()
        assertEquals(listOf(now, now + 100, now + 200), listOf(30, 33, 41).map { fixed.big(it) })
        val auto = fixed.copy(handNumber = 41).let { it.withSettings(it.settings.copy(fixedIncrement = 0)).game() }
        assertEquals(now + 200, auto.big(41))
        assertTrue(auto.big(49) > now + 200)
    }

    @Test
    fun newFirstBigBlindIsPlayedAsTypedWhenBlindsDoNotRise() {
        val g = atHand30()
        val c = g.withSettings(g.settings.copy(escalationEnabled = false, levels = BlindLevels.generate(500, 12))).game()
        assertEquals(500L, c.big(30))
    }

    @Test
    fun invalidSettingsRejected() {
        val g = game("A", "B", "C")
        assertEquals(
            Outcome.Rejected(listOf(GameError.HANDS_PER_LEVEL_NOT_POSITIVE)),
            g.withSettings(g.settings.copy(handsPerLevel = 0)),
        )
        assertEquals(
            Outcome.Rejected(listOf(GameError.STACK_NOT_POSITIVE, GameError.STARTING_STACK_LOCKED)),
            g.withSettings(g.settings.copy(startingStack = 0)),
        )
    }

    @Test
    fun changedSettingsDoNotAlterHistory() {
        val g = game("A", "B", "C").win("A", "B").win("B", "C")
        val out = g.withSettings(g.settings.copy(escalationEnabled = false)).game()
        assertEquals(g.history, out.history)
        assertEquals(g.players, out.players)
        assertEquals(g.roles, out.roles)
        assertEquals(g.handNumber, out.handNumber)
    }
}
