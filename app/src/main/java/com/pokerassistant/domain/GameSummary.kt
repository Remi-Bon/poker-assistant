package com.pokerassistant.domain

import kotlinx.serialization.Serializable

/** [handsWon] is null when some results are missing. */
@Serializable
data class RankedPlayer(val name: String, val rebuys: Int, val handsWon: Int? = null)

@Serializable
data class HandRecord(val name: String, val amount: Long, val hand: Int)

/**
 * End-of-game sheet. [biggestWin], [biggestLoss] and the hands won are only given when every hand has its result;
 * [missingResults] = tracked hands ended without one.
 */
@Serializable
data class GameSummary(
    val hands: Int, val ranking: List<RankedPlayer>, val missingResults: Int = 0,
    val biggestWin: HandRecord? = null, val biggestLoss: HandRecord? = null,
)

/** Null while the game is not over. */
fun Game.summary(): GameSummary? {
    if (winner == null) return null
    val stackBefore = history.associate { before -> before.handNumber to before.players.associate { it.id to it.stack } }
    // Out later = ranked higher; out on the same hand, the bigger stack before it is ranked higher.
    val ranked = players.sortedWith(
        compareByDescending<Player> { it.status != PlayerStatus.ELIMINATED }
            .thenByDescending { it.eliminatedAtHand }
            .thenByDescending { stackBefore[it.eliminatedAtHand]?.get(it.id) ?: 0 },
    )
    // Each state holds the result of the hand that led to it.
    val results = history.indices.map { i -> history[i].handNumber to (history.getOrNull(i + 1) ?: this).lastResult }
    val missing = results.count { it.second == null }
    val complete = settings.chipTrackingEnabled && missing == 0
    val names = players.associate { it.id to it.name }
    fun record(amounts: (HandResult) -> Map<Long, Long>) = if (!complete) null else results
        .flatMap { (hand, result) -> amounts(result!!).map { (id, amount) -> HandRecord(names.getValue(id), amount, hand) } }
        .maxByOrNull { it.amount }
    return GameSummary(
        hands = history.size,
        ranking = ranked.map { p ->
            RankedPlayer(p.name, p.rebuys, if (complete) results.count { p.id in it.second!!.gains } else null)
        },
        missingResults = if (settings.chipTrackingEnabled) missing else 0,
        biggestWin = record { it.gains },
        biggestLoss = record { it.payments },
    )
}
