package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RebuyTest {
    private val rules = Settings(rebuysEnabled = true)
    private fun Outcome.ok() = (this as Outcome.Ok).game
    private fun game(settings: Settings = rules) = newGame(listOf("A", "B", "C", "D"), settings).ok()
    private fun Game.p(name: String) = players.first { it.name == name }
    private fun Game.win(winner: String, vararg losers: String, amount: Long? = null): Game {
        val paid = losers.associate { p(it).id to (amount ?: p(it).stack) }
        return finishHand(HandResult(mapOf(p(winner).id to paid.values.sum()), paid)).ok()
    }

    @Test
    fun eliminatedPlayerSitsOutOneRoundThenComesBackOnceWithHalfAStack() {
        var g = game().win("A", "B")
        listOf(3, 2, 1).forEach { wait ->
            assertEquals(wait, g.handsBeforeRebuy(g.p("B")))
            assertEquals(Outcome.Rejected(listOf(GameError.REBUY_NOT_ALLOWED)), g.rebuy(g.p("B").id))
            g = g.finishHand().ok()
        }
        g = g.rebuy(g.p("B").id).ok()
        assertEquals(500L, g.p("B").stack)
        assertEquals(PlayerStatus.ACTIVE, g.p("B").status)
        g = g.win("A", "B")
        assertNull(g.handsBeforeRebuy(g.p("B")))
    }

    @Test
    fun noRebuyWhenOffOrPastTheLastLevel() {
        val off = game(Settings()).win("A", "B")
        assertNull(off.handsBeforeRebuy(off.p("B")))
        val late = game(rules.copy(handsPerLevel = 1, lastRebuyLevel = 2)).win("A", "B")
        assertEquals(3, late.handsBeforeRebuy(late.p("B")))
        assertNull(late.finishHand().ok().let { it.handsBeforeRebuy(it.p("B")) })
    }

    @Test
    fun rebuyReopensAFinishedGameAtOnce() {
        val over = game().win("A", "B", "C", "D")
        val again = over.rebuy(over.p("C").id).ok()
        assertNull(again.winner)
        assertEquals(2, again.handNumber)
    }

    @Test
    fun casePlanKeepsEnoughChipsForEveryRebuy() {
        val cases = listOf(
            mapOf(1 to 100, 5 to 100, 25 to 100, 50 to 50, 100 to 50, 500 to 50, 1000 to 50),
            mapOf(5 to 100, 10 to 50, 25 to 100, 100 to 50), mapOf(1 to 500), mapOf(5 to 150, 25 to 150, 100 to 100, 500 to 50),
        )
        for (case in cases) for (players in 2..10) {
            val rebuys = players - 1
            val plan = chipPlan(case, players, rebuys) ?: continue
            assertEquals(plan.stack / 2, plan.rebuyChips.entries.sumOf { (value, count) -> value.toLong() * count })
            CHIP_VALUES.forEach { v ->
                assertTrue("$players: $v", (plan.chips[v] ?: 0) * players + (plan.rebuyChips[v] ?: 0) * rebuys <= (case[v] ?: 0))
            }
        }
        assertTrue(chipPlan(cases[0], 6, 5) != null)
    }

    @Test
    fun summaryRanksByExitAndGivesStatisticsOnlyWhenEveryHandHasItsResult() {
        val g = game().win("B", "C", amount = 200).win("A", "B", "C").win("A", "D")
        assertEquals(
            GameSummary(
                3, listOf(RankedPlayer("A", 0, 2), RankedPlayer("D", 0, 0), RankedPlayer("B", 0, 1), RankedPlayer("C", 0, 0)),
                biggestWin = HandRecord("A", 2000, 2), biggestLoss = HandRecord("B", 1200, 2),
            ),
            g.summary(),
        )
        val skipped = game().finishHand().ok().win("A", "B", "C", "D").summary()!!
        assertEquals(1, skipped.missingResults)
        assertNull(skipped.biggestWin)
        assertNull(skipped.ranking.first().handsWon)
        assertNull(game().summary())
    }
}
