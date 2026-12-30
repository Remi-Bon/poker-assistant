package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SidePotsTest {
    @Test
    fun shortAllInMakesASidePot() {
        val split = splitPots(listOf(Bet(1, 100), Bet(2, 300), Bet(3, 300)))
        assertEquals(PotSplit(listOf(Pot(300, listOf(1, 2, 3)), Pot(400, listOf(2, 3)))), split)
    }

    @Test
    fun foldedChipsStayInThePotsAndUncalledChipsGoBack() {
        val split = splitPots(listOf(Bet(1, 50, folded = true), Bet(2, 100), Bet(3, 250), Bet(4, 600), Bet(5, 0)))
        assertEquals(PotSplit(listOf(Pot(350, listOf(2, 3, 4)), Pot(300, listOf(3, 4))), refundTo = 4, refund = 350), split)
    }

    @Test
    fun noChipIsLostWhateverTheBets() {
        val random = java.util.Random(1)
        repeat(500) {
            val bets = List(6) { Bet(it.toLong(), random.nextInt(8) * 25L, random.nextInt(3) == 0) }
            val split = splitPots(bets)
            if (bets.any { it.amount > 0 && !it.folded }) assertEquals("$bets", bets.sumOf { it.amount }, split.pots.sumOf { it.amount } + split.refund)
            else assertEquals(emptyList<Pot>(), split.pots)
        }
    }
}
