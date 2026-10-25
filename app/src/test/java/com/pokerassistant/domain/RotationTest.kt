package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RotationTest {
    private fun game(vararg names: String): Game =
        (newGame(names.toList(), Settings()) as Outcome.Ok).game

    private fun Game.next(): Game = (finishHand() as Outcome.Ok).game

    private fun Game.nameOf(id: Long) = players.first { it.id == id }.name

    private fun Game.roleNames() = Triple(nameOf(roles.dealerId), nameOf(roles.smallBlindId), nameOf(roles.bigBlindId))

    private fun Game.withStatus(name: String, status: PlayerStatus) =
        copy(players = players.map { if (it.name == name) it.copy(status = status) else it })

    @Test
    fun newGameStartsHandOneWithFirstPlayerAsDealer() {
        val g = game("A", "B", "C")
        assertEquals(Triple("A", "B", "C"), g.roleNames())
        assertEquals(1, g.handNumber)
        assertEquals(listOf(1L, 2L, 3L), g.players.map { it.id })
        assertEquals(4L, g.nextPlayerId)
        assertEquals(listOf(1000L, 1000L, 1000L), g.players.map { it.stack })
        assertEquals(emptyList<Game>(), g.history)
    }

    @Test
    fun rolesRotateOneSeatPerHand() {
        val g = game("A", "B", "C").next()
        assertEquals(Triple("B", "C", "A"), g.roleNames())
        assertEquals(2, g.handNumber)
        assertEquals(1, g.history.size)
        assertEquals(1, g.history.last().handNumber)
    }

    @Test
    fun headsUpDealerIsSmallBlind() {
        val g = game("A", "B")
        assertEquals(Triple("A", "A", "B"), g.roleNames())
        assertEquals(Triple("B", "B", "A"), g.next().roleNames())
    }

    @Test
    fun absentDealerIsSkippedAndNextDealerIsFirstPresentAfterHisSeat() {
        val g = game("A", "B", "C", "D").withStatus("A", PlayerStatus.ABSENT).next()
        assertEquals("B", g.nameOf(g.roles.dealerId))
    }

    @Test
    fun eliminatedAndAbsentPlayersGetNoRole() {
        val g = game("A", "B", "C", "D").withStatus("C", PlayerStatus.ABSENT)
        val roles = computeRoles(g.players, afterPlayerId = null)!!
        assertEquals(Triple("A", "B", "D"), Triple(g.nameOf(roles.dealerId), g.nameOf(roles.smallBlindId), g.nameOf(roles.bigBlindId)))
        val e = game("A", "B", "C", "D").withStatus("A", PlayerStatus.ELIMINATED)
        val r2 = computeRoles(e.players, afterPlayerId = null)!!
        assertEquals(Triple("B", "C", "D"), Triple(e.nameOf(r2.dealerId), e.nameOf(r2.smallBlindId), e.nameOf(r2.bigBlindId)))
    }

    @Test
    fun finishHandRejectedBelowTwoActivePlayers() {
        val g = game("A", "B", "C").withStatus("B", PlayerStatus.ABSENT).withStatus("C", PlayerStatus.ELIMINATED)
        assertEquals(1, g.activePlayers().size)
        assertEquals(Outcome.Rejected(listOf(GameError.NOT_ENOUGH_ACTIVE_PLAYERS)), g.finishHand())
    }

    @Test
    fun newGameRejectsInvalidNamesAndSettings() {
        assertEquals(
            Outcome.Rejected(listOf(GameError.TOO_FEW_PLAYERS, GameError.STACK_NOT_POSITIVE)),
            newGame(listOf("A"), Settings(startingStack = 0)),
        )
        assertEquals(
            Outcome.Rejected(listOf(GameError.NAME_DUPLICATE, GameError.LEVELS_EMPTY)),
            newGame(listOf("A", "a"), Settings(levels = emptyList())),
        )
    }

    @Test
    fun winnerIsOnlyNonEliminatedPlayer() {
        val g = game("A", "B", "C")
        assertNull(g.winner)
        val won = g.withStatus("A", PlayerStatus.ELIMINATED).withStatus("B", PlayerStatus.ELIMINATED)
        assertEquals("C", won.winner?.name)
    }

    @Test
    fun absentNonEliminatedPlayerPreventsWinner() {
        val g = game("A", "B", "C").withStatus("A", PlayerStatus.ELIMINATED).withStatus("B", PlayerStatus.ABSENT)
        assertNull(g.winner)
    }

    @Test
    fun finishHandOnFinishedGameIsGameOver() {
        val g = game("A", "B", "C").withStatus("A", PlayerStatus.ELIMINATED).withStatus("B", PlayerStatus.ELIMINATED)
        assertEquals(Outcome.Rejected(listOf(GameError.GAME_OVER)), g.finishHand())
    }
}
