package com.pokerassistant.domain

/** Everything one player put in during the hand; a [folded] player can no longer win any pot. */
data class Bet(val playerId: Long, val amount: Long, val folded: Boolean = false)

/** [playerIds] = who can win it. */
data class Pot(val amount: Long, val playerIds: List<Long>)

/** [pots]: the main pot first, then the side pots. [refund]: what nobody called and goes back to [refundTo]. */
data class PotSplit(val pots: List<Pot>, val refundTo: Long? = null, val refund: Long = 0)

/** Splits the [bets] of a hand into pots. Bets of 0 are ignored; no pot at all while everybody has folded. */
fun splitPots(bets: List<Bet>): PotSplit {
    val placed = bets.filter { it.amount > 0 }.sortedByDescending { it.amount }
    if (placed.none { !it.folded }) return PotSplit(emptyList())
    val top = placed.first()
    val refund = if (top.folded) 0 else top.amount - (placed.getOrNull(1)?.amount ?: 0)
    val called = bets.map { if (it.playerId == top.playerId) it.copy(amount = it.amount - refund) else it }
    val steps = called.filter { !it.folded && it.amount > 0 }.map { it.amount }.distinct().sorted()
    var from = 0L
    val pots = steps.map { step ->
        val to = if (step == steps.last()) Long.MAX_VALUE else step // a folded bet above every other one stays in the last pot
        val amount = called.sumOf { minOf(it.amount, to) - minOf(it.amount, from) }
        from = step
        Pot(amount, called.filter { !it.folded && it.amount >= step }.map { it.playerId })
    }
    return PotSplit(pots, top.playerId.takeIf { refund > 0 }, refund)
}
