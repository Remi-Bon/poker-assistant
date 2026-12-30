package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChipPlanTest {
    private val case500 = mapOf(1 to 100, 5 to 100, 25 to 100, 50 to 50, 100 to 50, 500 to 50, 1000 to 50)
    private val case300 = mapOf(5 to 100, 10 to 50, 25 to 100, 100 to 50)

    @Test
    fun everyPlanFitsTheCaseAndItsBlindsArePayable() {
        for (case in listOf(case500, case300, mapOf(1 to 500), mapOf(5 to 60, 25 to 60, 100 to 40), mapOf(10 to 80, 25 to 80, 100 to 40))) {
            for (players in 2..10) {
                val plan = chipPlan(case, players) ?: continue
                plan.chips.forEach { (value, count) -> assertTrue("$players: $value", count in 1..(case[value] ?: 0) / players) }
                val smallest = plan.chips.keys.first()
                assertEquals(smallest.toLong(), plan.smallBlind)
                assertTrue(plan.chips.getValue(smallest) >= 4)
                assertEquals(0L, plan.increment % plan.bigBlind)
                assertTrue(plan.increment > 0)
                assertTrue(plan.stack >= 10 * plan.bigBlind)
            }
        }
    }

    @Test
    fun aUsualCaseGivesDeepStacksToTenPlayers() {
        (2..8).forEach { assertEquals(100L, chipPlan(case500, it)!!.let { p -> p.stack / p.bigBlind }) }
        assertTrue(chipPlan(case500, 10) != null)
    }

    @Test
    fun addedValuesAreDealtAndZeroesIgnored() {
        val plan = chipPlan(mapOf(1 to 0, 25 to 0, 100 to 100, 500 to 100, 1000 to 50, 5000 to 50), 5)!!
        assertEquals(100L, plan.smallBlind)
        assertTrue(plan.chips.getValue(5000) > 0)
        assertTrue(chipPlan(mapOf(999_998 to 100, 999_999 to 100), 2, 1) != null) // no huge table, no overflow
    }

    @Test
    fun emptyOrTooSmallCaseGivesNothing() {
        assertNull(chipPlan(emptyMap(), 6))
        assertNull(chipPlan(mapOf(5 to 5, 100 to 3), 6))
    }
}
