package com.pokerassistant.share

import com.pokerassistant.domain.Game
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.winner
import kotlinx.serialization.Serializable

/**
 * What a guest announces for one player at the end of hand number [hand]: chips [won] from the others, or paid into the
 * pot (0 = nothing). It only pre-fills the host's form: the host still validates the hand.
 */
@Serializable
data class HandReport(val hand: Int, val player: Long, val won: Boolean, val amount: Long)

private const val MAX_AMOUNT = 999_999_999_999 // as many digits as the amount fields accept

/** False for a hand already finished, a player who is not in it, or an impossible amount. */
fun Game.accepts(report: HandReport): Boolean {
    val player = players.firstOrNull { it.id == report.player && it.status == PlayerStatus.ACTIVE } ?: return false
    return settings.chipTrackingEnabled && winner == null && report.hand == handNumber &&
        if (report.won) report.amount in 1..MAX_AMOUNT else report.amount in 0..player.stack
}
