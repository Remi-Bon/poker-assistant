package com.pokerassistant.domain

import kotlin.math.roundToLong

/** Chip values the case can hold, smallest first. */
val CHIP_VALUES = listOf(1, 5, 10, 25, 50, 100, 500, 1000)

/** What each player gets ([chips]: value -> count, smallest first) and the matching blinds. */
data class ChipPlan(val chips: Map<Int, Int>, val smallBlind: Long, val increment: Long) {
    val stack: Long get() = chips.entries.sumOf { (value, count) -> value.toLong() * count }
    val bigBlind: Long get() = smallBlind * 2
}

/** Stack sizes to try, in big blinds: the deepest one the case allows wins. */
private val DEPTHS = listOf(100, 80, 60, 50, 40, 30, 20, 10)
private const val MAX_OF_ONE_VALUE = 25
private const val MIN_SMALLEST_CHIPS = 4 // enough to post small blinds without asking for change every hand

/**
 * Splits [case] (chip value -> number owned) equally between [players]. The small blind is one chip of the smallest
 * value dealt and the big blind rises by a multiple of itself, so every blind can be paid with the chips on the table.
 * Null when the case is too small.
 */
fun chipPlan(case: Map<Int, Int>, players: Int): ChipPlan? {
    val available = CHIP_VALUES.associateWith { minOf((case[it] ?: 0) / players, MAX_OF_ONE_VALUE) }.filterValues { it > 0 }
    for (depth in DEPTHS) {
        val (small, share) = available.keys
            .mapNotNull { small -> bestShare(available.filterKeys { it >= small }, small * 2 * depth)?.let { small to it } }
            .minByOrNull { (_, share) -> share.cost } ?: continue
        // Aims at about 20 big blinds left on the whole table at the 12th level.
        val rise = (players * depth / 20.0 / 11).roundToLong().coerceIn(1, 2)
        return ChipPlan(share.chips, small.toLong(), rise * small * 2)
    }
    return null
}

private class Share(val chips: Map<Int, Int>, val cost: Double)

/** Chips adding up to exactly [stack], as close as possible to a comfortable count of each value (many small, few big). */
private fun bestShare(available: Map<Int, Int>, stack: Int): Share? {
    val values = available.keys.filter { it <= stack }
    val small = values.firstOrNull() ?: return null
    val unit = values.reduce(::gcd)
    if (stack % unit != 0) return null
    val size = stack / unit + 1
    var costs = IntArray(size) { if (it == 0) 0 else Int.MAX_VALUE } // cheapest way to reach each sum with the values seen
    val picks = values.map { value ->
        val ideal = if (value <= small * 8) 8 else 3
        val next = IntArray(size) { Int.MAX_VALUE }
        val pick = IntArray(size)
        for (count in (if (value == small) MIN_SMALLEST_CHIPS else 0)..available.getValue(value)) {
            val shift = count * (value / unit)
            for (sum in shift until size) {
                val before = costs[sum - shift]
                if (before == Int.MAX_VALUE) continue
                val cost = before + (count - ideal) * (count - ideal)
                if (cost < next[sum]) {
                    next[sum] = cost
                    pick[sum] = count
                }
            }
        }
        costs = next
        pick
    }
    if (costs.last() == Int.MAX_VALUE) return null
    var sum = size - 1
    val counts = values.indices.reversed().associate { i ->
        val count = picks[i][sum]
        sum -= count * (values[i] / unit)
        values[i] to count
    }
    return Share(counts.filterValues { it > 0 }.toSortedMap(), costs.last().toDouble() / values.size)
}

private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
