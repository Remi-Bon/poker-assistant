package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
