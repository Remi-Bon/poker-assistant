package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HandResultTest {
    private fun game(vararg names: String, settings: Settings = Settings()): Game =
        (newGame(names.toList(), settings) as Outcome.Ok).game

    private fun Game.id(name: String) = players.first { it.name == name }.id

    private fun Game.stack(name: String) = players.first { it.name == name }.stack

    private fun Game.result(gains: Map<String, Long>, payments: Map<String, Long>) =
        HandResult(gains.mapKeys { id(it.key) }, payments.mapKeys { id(it.key) })

    private fun Game.finish(gains: Map<String, Long>, payments: Map<String, Long>) =
        finishHand(result(gains, payments))

    private fun Outcome.game() = (this as Outcome.Ok).game

    @Test
    fun winnerGainsAndPayersPay() {
        val g = game("A", "B", "C").finish(mapOf("A" to 300), mapOf("B" to 200, "C" to 100)).game()
        assertEquals(listOf(1300L, 800L, 900L), g.players.map { it.stack })
        assertEquals(3000L, g.players.sumOf { it.stack })
        assertEquals(2, g.handNumber)
        assertEquals(1, g.history.size)
    }

    @Test
    fun splitEvenlyGivesRemainderToFirstPayers() {
        assertEquals(mapOf(2L to 34L, 3L to 33L, 4L to 33L), splitEvenly(100, listOf(2, 3, 4)))
        assertEquals(emptyMap<Long, Long>(), splitEvenly(100, emptyList()))
    }

    @Test
    fun paymentAboveStackRejectedAndNothingChanges() {
        val g = game("A", "B", "C")
        assertEquals(
            Outcome.Rejected(listOf(GameError.PAYMENT_EXCEEDS_STACK)),
            g.finish(mapOf("A" to 1500), mapOf("B" to 1500)),
        )
    }

    @Test
    fun zeroOrNegativeGainRejected() {
        val g = game("A", "B", "C")
        assertEquals(Outcome.Rejected(listOf(GameError.GAIN_NOT_POSITIVE)), g.finish(mapOf("A" to 0), emptyMap()))
        assertEquals(Outcome.Rejected(listOf(GameError.GAIN_NOT_POSITIVE)), g.finish(mapOf("A" to -100, "C" to 100), emptyMap()))
        assertEquals(Outcome.Rejected(listOf(GameError.GAIN_NOT_POSITIVE)), g.finishHand(HandResult(emptyMap(), emptyMap())))
    }

    @Test
    fun zeroOrNegativePaymentRejected() {
        val g = game("A", "B", "C")
        assertEquals(
            Outcome.Rejected(listOf(GameError.PAYMENT_NOT_POSITIVE, GameError.UNBALANCED)),
            g.finish(mapOf("A" to 100), mapOf("B" to 100, "C" to -50)),
        )
        assertEquals(
            Outcome.Rejected(listOf(GameError.PAYMENT_NOT_POSITIVE)),
            g.finish(mapOf("A" to 100), mapOf("B" to 100, "C" to 0)),
        )
    }

    @Test
    fun unbalancedRejected() {
        assertEquals(
            Outcome.Rejected(listOf(GameError.UNBALANCED)),
            game("A", "B", "C").finish(mapOf("A" to 300), mapOf("B" to 200)),
        )
    }

    @Test
    fun playerCannotBothWinAndPay() {
        assertEquals(
            Outcome.Rejected(listOf(GameError.WINNER_ALSO_PAYS)),
            game("A", "B", "C").finish(mapOf("A" to 100, "B" to 100), mapOf("B" to 100, "C" to 100)),
        )
    }

    @Test
    fun unknownOrInactivePlayerRejected() {
        val g = game("A", "B", "C")
        assertEquals(
            Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER)),
            g.finishHand(HandResult(mapOf(99L to 100L), mapOf(g.id("B") to 100L))),
        )
        val absent = g.copy(players = g.players.map { if (it.name == "C") it.copy(status = PlayerStatus.ABSENT) else it })
        assertEquals(
            Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER)),
            absent.finish(mapOf("A" to 100), mapOf("C" to 100)),
        )
    }

    @Test
    fun allErrorsAreCollectedInEnumOrder() {
        val g = game("A", "B", "C")
        assertEquals(
            Outcome.Rejected(
                listOf(
                    GameError.UNKNOWN_PLAYER, GameError.GAIN_NOT_POSITIVE, GameError.PAYMENT_NOT_POSITIVE,
                    GameError.PAYMENT_EXCEEDS_STACK, GameError.UNBALANCED, GameError.WINNER_ALSO_PAYS,
                ),
            ),
            g.finishHand(
                HandResult(
                    gains = mapOf(99L to 100L, g.id("A") to 0L, g.id("B") to 5L),
                    payments = mapOf(g.id("B") to 2000L, g.id("C") to -1L),
                ),
            ),
        )
    }

    @Test
    fun playerAtZeroIsEliminatedAndSkippedForRoles() {
        val g = game("A", "B", "C", "D").finish(mapOf("A" to 1000), mapOf("B" to 1000)).game()
        assertEquals(PlayerStatus.ELIMINATED, g.players.first { it.name == "B" }.status)
        assertEquals(2, g.handNumber)
        val roleIds = listOf(g.roles.dealerId, g.roles.smallBlindId, g.roles.bigBlindId)
        assertEquals(listOf("C", "D", "A"), roleIds.map { id -> g.players.first { it.id == id }.name })
        assertNull(g.winner)
    }

    @Test
    fun lastSurvivorEndsTheGame() {
        val start = game("A", "B")
        val g = start.finish(mapOf("A" to 1000), mapOf("B" to 1000)).game()
        assertEquals("A", g.winner?.name)
        assertEquals(1, g.handNumber)
        assertEquals(start.roles, g.roles)
        assertEquals(2000L, g.stack("A"))
        assertEquals(1, g.history.size)
        assertEquals(Outcome.Rejected(listOf(GameError.GAME_OVER)), g.finishHand())
        assertEquals(Outcome.Rejected(listOf(GameError.GAME_OVER)), g.finishHand(HandResult(emptyMap(), emptyMap())))
    }

    @Test
    fun nextRolesAreComputedAfterEliminationOfTheDealer() {
        val g = game("A", "B", "C").finish(mapOf("B" to 1000), mapOf("A" to 1000)).game()
        assertEquals(PlayerStatus.ELIMINATED, g.players.first { it.name == "A" }.status)
        val names = listOf(g.roles.dealerId, g.roles.smallBlindId, g.roles.bigBlindId).map { id -> g.players.first { it.id == id }.name }
        assertEquals(listOf("B", "B", "C"), names)
    }

    @Test
    fun bustingTheSecondToLastActivePlayerWhileAnotherIsAbsentIsRecordedAndRolesAreKept() {
        val g0 = game("A", "B", "C")
        val g = g0.copy(players = g0.players.map { if (it.name == "C") it.copy(status = PlayerStatus.ABSENT) else it })
        val out = g.finish(mapOf("A" to 1000), mapOf("B" to 1000)).game()
        assertEquals(listOf(2000L, 0L, 1000L), out.players.map { it.stack })
        assertEquals(PlayerStatus.ELIMINATED, out.players.first { it.name == "B" }.status)
        assertEquals(2, out.handNumber)
        assertEquals(g.roles, out.roles)
        assertEquals(1, out.history.size)
        assertEquals(g.copy(history = emptyList()), out.history.last())
        assertEquals(g, out.undo().game())
    }

    @Test
    fun nullResultLeavesStacksUntouched() {
        val g = game("A", "B", "C").finishHand(null).game()
        assertEquals(listOf(1000L, 1000L, 1000L), g.players.map { it.stack })
        assertEquals(2, g.handNumber)
    }

    @Test
    fun chipTrackingDisabledIgnoresResult() {
        val g = game("A", "B", "C", settings = Settings(chipTrackingEnabled = false))
        val out = g.finishHand(HandResult(mapOf(g.id("A") to 500L), emptyMap())).game()
        assertEquals(listOf(1000L, 1000L, 1000L), out.players.map { it.stack })
        assertEquals(2, out.handNumber)
    }
}
