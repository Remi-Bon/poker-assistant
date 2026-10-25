package com.pokerassistant.domain

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

object BlindLevels {
    /** Big blind of rank i = start * growth^i, rounded to 2 significant digits (half up; whole number below 100). */
    fun generate(startBigBlind: Long, count: Int, growth: Double = 1.5): List<BlindLevel> =
        List(count) { i ->
            val big = roundBlind(startBigBlind * growth.pow(i))
            BlindLevel(smallBlind = (big + 1) / 2, bigBlind = big)
        }

    private fun roundBlind(v: Double): Long {
        if (v < 100) return Math.round(v)
        val step = 10.0.pow(floor(log10(v)) - 1)
        return Math.round(v / step) * step.toLong()
    }
}

/** Zero-based position in [Settings.levels] of the level played at [handNumber]; correct even if two levels are equal. */
fun Settings.levelIndexAt(handNumber: Int): Int =
    if (escalationEnabled) minOf((handNumber - 1) / handsPerLevel, levels.lastIndex) else 0

/** Requires [validate] to pass first (non-empty levels, positive handsPerLevel). */
fun Settings.levelAt(handNumber: Int): BlindLevel = levels[levelIndexAt(handNumber)]

fun Settings.nextLevelAt(handNumber: Int): BlindLevel? =
    if (escalationEnabled) levels.getOrNull(levelIndexAt(handNumber) + 1) else null

/** Null when escalation is off or already on the last level. Requires [validate] to pass first. */
fun Settings.handsUntilNextLevel(handNumber: Int): Int? =
    if (nextLevelAt(handNumber) == null) null else handsPerLevel - (handNumber - 1) % handsPerLevel
