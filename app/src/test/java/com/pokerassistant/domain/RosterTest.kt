package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RosterTest {
    private fun game(vararg names: String): Game =
        (newGame(names.toList(), Settings()) as Outcome.Ok).game

    private fun Outcome.ok(): Game = (this as Outcome.Ok).game

    private fun Game.idOf(name: String) = players.first { it.name == name }.id

    private fun Game.nameOf(id: Long) = players.first { it.id == id }.name

    private fun Game.names() = players.map { it.name }

    private fun Game.roleNames() = Triple(nameOf(roles.dealerId), nameOf(roles.smallBlindId), nameOf(roles.bigBlindId))

    private fun Game.withStatus(name: String, status: PlayerStatus) =
        copy(players = players.map { if (it.name == name) it.copy(status = status) else it })

    @Test
    fun addedPlayerSitsRightAfterGivenPlayerWithStartingStack() {
        val g = game("A", "B", "C")
        val added = g.addPlayer("D", afterPlayerId = g.idOf("A")).ok()
        assertEquals(listOf("A", "D", "B", "C"), added.names())
        val d = added.players[1]
        assertEquals(g.settings.startingStack, d.stack)
        assertEquals(g.nextPlayerId, d.id)
        assertEquals(PlayerStatus.ACTIVE, d.status)
        assertEquals(g.nextPlayerId + 1, added.nextPlayerId)
        assertEquals(g.history, added.history)
        assertEquals(g.handNumber, added.handNumber)
    }

    @Test
    fun addedPlayerGetsNoRoleUntilHisTurn() {
        val g = game("A", "B", "C")
        val added = g.addPlayer("D", afterPlayerId = g.idOf("A")).ok()
        assertEquals(Triple("A", "B", "C"), added.roleNames())
        assertEquals("D", added.nameOf((added.finishHand() as Outcome.Ok).game.roles.dealerId))
    }

    @Test
    fun addPlayerRejectsDuplicateNameBlankAndEleventhPlayer() {
        val g = game("A", "B", "C")
        val a = g.idOf("A")
        assertEquals(Outcome.Rejected(listOf(GameError.NAME_DUPLICATE)), g.addPlayer(" a ", a))
        assertEquals(Outcome.Rejected(listOf(GameError.NAME_BLANK)), g.addPlayer("  ", a))
        assertEquals(Outcome.Rejected(listOf(GameError.NAME_TOO_LONG)), g.addPlayer("x".repeat(17), a))
        val full = game("1", "2", "3", "4", "5", "6", "7", "8", "9", "10")
        assertEquals(Outcome.Rejected(listOf(GameError.TOO_MANY_PLAYERS)), full.addPlayer("11", full.idOf("1")))
    }

    @Test
    fun eliminatedNameCanBeReusedButActiveOrAbsentNameCannot() {
        val g = game("A", "B", "Léa")
        val a = g.idOf("A")
        assertEquals(
            Outcome.Rejected(listOf(GameError.NAME_DUPLICATE)),
            g.addPlayer("léa", a),
        )
        assertEquals(
            Outcome.Rejected(listOf(GameError.NAME_DUPLICATE)),
            g.withStatus("Léa", PlayerStatus.ABSENT).addPlayer(" Léa ", a),
        )
        val re = g.withStatus("Léa", PlayerStatus.ELIMINATED).addPlayer("Léa", a).ok()
        assertEquals(listOf("A", "Léa", "B", "Léa"), re.names())
    }

    @Test
    fun eleventhSeatRefusedEvenWhenSomeAreEliminated() {
        val full = game("1", "2", "3", "4", "5", "6", "7", "8", "9", "10").withStatus("10", PlayerStatus.ELIMINATED)
        assertEquals(Outcome.Rejected(listOf(GameError.TOO_MANY_PLAYERS)), full.addPlayer("11", full.idOf("1")))
        assertEquals(Outcome.Rejected(listOf(GameError.TOO_MANY_PLAYERS)), full.addPlayer("10", full.idOf("1")))
    }

    @Test
    fun addPlayerRejectsUnknownAnchorAndNonPositiveStack() {
        val g = game("A", "B")
        assertEquals(Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER)), g.addPlayer("C", afterPlayerId = 99))
        assertEquals(Outcome.Rejected(listOf(GameError.STACK_NOT_POSITIVE)), g.addPlayer("C", g.idOf("A"), stack = 0))
    }

    @Test
    fun absentPlayerKeepsStackAndComesBack() {
        val g = game("A", "B", "C")
        val a = g.idOf("A")
        val hurt = g.copy(players = g.players.map { if (it.id == a) it.copy(stack = 640) else it })
        val absent = hurt.setPlayerStatus(a, PlayerStatus.ABSENT).ok()
        assertEquals(PlayerStatus.ABSENT, absent.players.first { it.id == a }.status)
        val back = absent.setPlayerStatus(a, PlayerStatus.ACTIVE).ok()
        assertEquals(hurt, back)
        assertEquals(640L, back.players.first { it.id == a }.stack)
    }

    @Test
    fun eliminatedPlayerCannotBeRevived() {
        val g = game("A", "B", "C").withStatus("A", PlayerStatus.ELIMINATED)
        val rejected = Outcome.Rejected(listOf(GameError.CANNOT_CHANGE_ELIMINATED))
        assertEquals(rejected, g.setPlayerStatus(g.idOf("A"), PlayerStatus.ACTIVE))
        assertEquals(rejected, g.setPlayerStatus(g.idOf("A"), PlayerStatus.ABSENT))
        assertEquals(rejected, g.setPlayerStatus(g.idOf("B"), PlayerStatus.ELIMINATED))
    }

    @Test
    fun withoutChipTrackingEliminationIsManualAndReversible() {
        val g = (newGame(listOf("A", "B"), Settings(chipTrackingEnabled = false)) as Outcome.Ok).game
        val over = g.setPlayerStatus(g.idOf("B"), PlayerStatus.ELIMINATED).ok()
        assertEquals("A", over.winner?.name)
        assertEquals(Outcome.Rejected(listOf(GameError.GAME_OVER)), over.setPlayerStatus(g.idOf("A"), PlayerStatus.ELIMINATED))
        assertEquals(g, over.setPlayerStatus(g.idOf("B"), PlayerStatus.ACTIVE).ok())
        // Busted while chips were tracked: comes back with chips, or the next hand would eliminate them again.
        val busted = over.copy(players = over.players.map { if (it.name == "B") it.copy(stack = 0) else it })
        val back = busted.setPlayerStatus(g.idOf("B"), PlayerStatus.ACTIVE).ok()
        assertEquals(PlayerStatus.ACTIVE, back.finishHand().ok().players[1].status)
    }

    @Test
    fun setStackCorrectsAndRebuyReopensAFinishedGameOnTheNextHand() {
        val g = game("A", "B")
        val (a, b) = g.players
        assertEquals(700L, g.setStack(a.id, 700).ok().players[0].stack)
        assertEquals(Outcome.Rejected(listOf(GameError.STACK_NOT_POSITIVE)), g.setStack(a.id, 0))
        assertEquals(Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER)), g.setStack(99, 10))
        val over = g.finishHand(HandResult(mapOf(a.id to 1000L), mapOf(b.id to 1000L))).ok()
        assertEquals(2, over.setStack(a.id, 1500).ok().players.count { it.id == a.id || it.status == PlayerStatus.ELIMINATED })
        val again = over.setStack(b.id, 500).ok()
        assertEquals(b.copy(stack = 500), again.players[1])
        assertEquals(2, again.handNumber)
        assertEquals("B", again.nameOf(again.roles.dealerId))
    }

    @Test
    fun firstToActFollowsTheBlinds() {
        fun Game.first() = firstToAct()!!.let { it.preFlop.name to it.postFlop.name }
        assertEquals("D" to "B", game("A", "B", "C", "D").first())
        assertEquals("A" to "B", game("A", "B", "C").first())
        assertEquals("A" to "B", game("A", "B").first()) // heads-up: the dealer starts, then the big blind
        assertEquals("A" to "B", game("A", "B", "C", "D").withStatus("D", PlayerStatus.ABSENT).first())
    }

    @Test
    fun movedDealerKeepsDealerRoleThisHandThenNextDealerFollowsNewSeat() {
        val g = game("A", "B", "C", "D").finishHand().ok() // dealer B
        val moved = g.movePlayer(g.idOf("B"), toIndex = 3).ok()
        assertEquals(listOf("A", "C", "D", "B"), moved.names())
        assertEquals(g.roles, moved.roles)
        assertEquals("A", moved.nameOf(moved.finishHand().ok().roles.dealerId))
    }

    @Test
    fun movePlayerClampsIndexAndKeepsOtherFields() {
        val g = game("A", "B", "C")
        assertEquals(listOf("C", "A", "B"), g.movePlayer(g.idOf("C"), -5).ok().names())
        assertEquals(listOf("B", "C", "A"), g.movePlayer(g.idOf("A"), 99).ok().names())
        val (a, b, c) = g.players
        assertEquals(g.copy(players = listOf(b, a, c)), g.movePlayer(b.id, 0).ok())
    }

    @Test
    fun unknownPlayerRejected() {
        val g = game("A", "B", "C")
        val rejected = Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER))
        assertEquals(rejected, g.setPlayerStatus(99, PlayerStatus.ABSENT))
        assertEquals(rejected, g.movePlayer(99, 0))
    }
}
