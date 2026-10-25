package com.pokerassistant.domain

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

object BlindLevels {
    /**
     * Big blind of rank i = start * growth^i, rounded (half up) to a step payable in chips: 10 below 100, else
     * 5 * 10^(digits - 2). Level 0 is exactly [startBigBlind]; never below 10; strictly increasing.
     */
    fun generate(startBigBlind: Long, count: Int, growth: Double = 1.5): List<BlindLevel> {
        var previous = 0L
        return List(count) { i ->
            val raw = startBigBlind * growth.pow(i)
            val step = if (raw < 100) 10L else 5 * 10.0.pow(floor(log10(raw)).toInt() - 1).toLong()
            var big = if (i == 0) startBigBlind else maxOf(floor(raw / step + 0.5).toLong() * step, 10L)
            if (big <= previous) big = previous + step
            previous = big
            BlindLevel(smallBlind = (big + 1) / 2, bigBlind = big)
        }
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
