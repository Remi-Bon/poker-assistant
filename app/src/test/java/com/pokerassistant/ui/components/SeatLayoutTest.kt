package com.pokerassistant.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeatLayoutTest {
    @Test
    fun seatPositionsFourSeatsAreTopRightBottomLeft() {
        val p = seatPositions(4)
        val expected = listOf(0f to -1f, 1f to 0f, 0f to 1f, -1f to 0f)
        expected.forEachIndexed { i, (x, y) ->
            assertEquals(x, p[i].x, 1e-4f)
            assertEquals(y, p[i].y, 1e-4f)
        }
    }

    @Test
    fun seatPositionsAreDistinctFor2To10Seats() {
        for (n in 2..10) {
            val p = seatPositions(n)
            assertEquals(n, p.size)
            for (i in 0 until n) for (j in i + 1 until n) {
                assertTrue("n=$n seats $i,$j", kotlin.math.hypot(p[i].x - p[j].x, p[i].y - p[j].y) > 1e-3f)
            }
        }
    }
}
