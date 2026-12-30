package com.pokerassistant.domain

import kotlin.math.roundToLong

/** Usual chip values, smallest first; a case may hold others. */
val CHIP_VALUES = listOf(1, 5, 10, 25, 50, 100, 500, 1000)

/**
 * What each player gets ([chips]: value -> count, smallest first) and the matching blinds. [rebuyChips]: what a player
 * who comes back gets (half a stack), taken from the chips left in the case; empty without rebuys.
 */
data class ChipPlan(val chips: Map<Int, Int>, val smallBlind: Long, val increment: Long, val rebuyChips: Map<Int, Int> = emptyMap()) {
    val stack: Long get() = chips.entries.sumOf { (value, count) -> value.toLong() * count }
    val bigBlind: Long get() = smallBlind * 2
}

/** Stack sizes to try, in big blinds: the deepest one the case allows wins. */
private val DEPTHS = listOf(100, 80, 60, 50, 40, 30, 20, 10)
private const val MAX_OF_ONE_VALUE = 25
private const val MAX_SUMS = 20_000 // keeps unusual values (999 and 1000...) from needing huge tables
private const val MIN_SMALLEST_CHIPS = 4 // enough to post small blinds without asking for change every hand

/**
 * Splits [case] (chip value -> number owned) equally between [players]. The small blind is one chip of the smallest
 * value dealt and the big blind rises by a multiple of itself, so every blind can be paid with the chips on the table.
 * [rebuys] half stacks stay in the case for the players who come back. Null when the case is too small.
 */
fun chipPlan(case: Map<Int, Int>, players: Int, rebuys: Int = 0): ChipPlan? {
    fun perPack(packs: Int, used: Map<Int, Int> = emptyMap()) =
        case.keys.filter { it > 0 }.sorted().associateWith { minOf(((case[it] ?: 0) - (used[it] ?: 0) * players) / packs, MAX_OF_ONE_VALUE) }.filterValues { it > 0 }

    fun plan(small: Int, depth: Int, available: Map<Int, Int>): Pair<Share, Share?>? {
        val share = bestShare(available.filterKeys { it >= small }, small * 2 * depth, MIN_SMALLEST_CHIPS) ?: return null
        if (rebuys == 0) return share to null
        val left = perPack(rebuys, share.chips).filterKeys { it >= small }
        return bestShare(left, small * depth, 0)?.let { share to it }
    }

    val available = perPack(players)
    val shared = perPack(players + rebuys) // smaller stacks of each value, when the usual ones leave too little for the rebuys
    for (depth in DEPTHS) {
        val (small, shares) = available.keys
            .mapNotNull { small -> (plan(small, depth, available) ?: plan(small, depth, shared))?.let { small to it } }
            .minByOrNull { (_, shares) -> shares.first.cost } ?: continue
        // Aims at about 20 big blinds left on the whole table at the 12th level.
        val rise = (players * depth / 20.0 / 11).roundToLong().coerceIn(1, 2)
        return ChipPlan(shares.first.chips, small.toLong(), rise * small * 2, shares.second?.chips.orEmpty())
    }
    return null
}

private class Share(val chips: Map<Int, Int>, val cost: Double)

/** Chips adding up to exactly [stack], as close as possible to a comfortable count of each value (many small, few big), with at least [minSmallest] chips of the smallest one. */
private fun bestShare(available: Map<Int, Int>, stack: Int, minSmallest: Int): Share? {
    val values = available.keys.filter { it <= stack }
    val small = values.firstOrNull() ?: return null
    val unit = values.reduce(::gcd)
    if (stack % unit != 0 || stack / unit > MAX_SUMS) return null
    val size = stack / unit + 1
    var costs = IntArray(size) { if (it == 0) 0 else Int.MAX_VALUE } // cheapest way to reach each sum with the values seen
    val picks = values.map { value ->
        val ideal = if (value <= small * 8) 8 else 3
        val next = IntArray(size) { Int.MAX_VALUE }
        val pick = IntArray(size)
        for (count in (if (value == small) minSmallest else 0)..available.getValue(value)) {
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
