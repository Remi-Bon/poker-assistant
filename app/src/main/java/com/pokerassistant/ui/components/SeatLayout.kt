package com.pokerassistant.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Position on the table ellipse, each axis in -1..1 (y grows downward). */
data class SeatPosition(val x: Float, val y: Float)

/** Seat 0 at top centre, then clockwise. */
fun seatPositions(count: Int): List<SeatPosition> = List(count) { i ->
    val angle = -PI / 2 + 2 * PI * i / count
    SeatPosition(cos(angle).toFloat(), sin(angle).toFloat())
}
