package com.pokerassistant.domain

import kotlinx.serialization.Serializable

@Serializable
data class HandResult(val gains: Map<Long, Long>, val payments: Map<Long, Long>)

/** [now] starts the clock of the timed levels, see [msUntilNextLevel]. */
fun newGame(names: List<String>, settings: Settings, now: Long = 0): Outcome {
    val errors = validateNames(names) + settings.validate()
    if (errors.isNotEmpty()) return Outcome.Rejected(errors)
    val players = names.mapIndexed { i, name -> Player(i + 1L, name.trim(), settings.startingStack) }
    val roles = computeRoles(players, afterPlayerId = null)!!
    return Outcome.Ok(Game(players, settings, handNumber = 1, roles = roles, nextPlayerId = players.size + 1L, levelStartedAt = now))
}

fun Game.activePlayers(): List<Player> = players.filter { it.status == PlayerStatus.ACTIVE }

val Game.winner: Player?
    get() = players.filter { it.status != PlayerStatus.ELIMINATED }.singleOrNull()

/** Splits [total] among [payerIds]; the remainder goes 1 by 1 to the first payers, in list order. */
fun splitEvenly(total: Long, payerIds: List<Long>): Map<Long, Long> {
    if (payerIds.isEmpty()) return emptyMap()
    val share = total / payerIds.size
    val extra = (total % payerIds.size).toInt()
    return payerIds.withIndex().associate { (i, id) -> id to share + if (i < extra) 1 else 0 }
}

/** All input errors of [result], in [GameError] order. */
private fun Game.validate(result: HandResult): List<GameError> {
    val activeIds = activePlayers().map { it.id }.toSet()
    val errors = mutableSetOf<GameError>()
    if (result.gains.isEmpty() || result.gains.values.any { it <= 0 }) errors += GameError.GAIN_NOT_POSITIVE
    if (result.payments.values.any { it <= 0 }) errors += GameError.PAYMENT_NOT_POSITIVE
    if ((result.gains.keys + result.payments.keys).any { it !in activeIds }) errors += GameError.UNKNOWN_PLAYER
    if (players.any { (result.payments[it.id] ?: 0) > it.stack }) errors += GameError.PAYMENT_EXCEEDS_STACK
    if (result.gains.values.sum() != result.payments.values.sum()) errors += GameError.UNBALANCED
    if (result.gains.keys.any { it in result.payments }) errors += GameError.WINNER_ALSO_PAYS
    return errors.sortedBy { it.ordinal }
}

/**
 * Applies [result] (ignored when chip tracking is off or null), eliminates players at 0, then moves to the next hand,
 * or ends the game (roles and hand number unchanged) when one non-eliminated player remains. Roles are kept when fewer
 * than 2 players are active afterwards. Rejected, with nothing changed, when fewer than 2 are active before the hand.
 * [now] is the time for timed levels.
 */
fun Game.finishHand(result: HandResult? = null, now: Long = 0): Outcome {
    if (winner != null) return Outcome.Rejected(listOf(GameError.GAME_OVER))
    if (activePlayers().size < 2) return Outcome.Rejected(listOf(GameError.NOT_ENOUGH_ACTIVE_PLAYERS))
    val applied = result?.takeIf { settings.chipTrackingEnabled }
    if (applied != null) validate(applied).let { if (it.isNotEmpty()) return Outcome.Rejected(it) }
    val updated = players.map { p ->
        val stack = p.stack + (applied?.gains?.get(p.id) ?: 0) - (applied?.payments?.get(p.id) ?: 0)
        if (stack == 0L && p.status != PlayerStatus.ELIMINATED) {
            p.copy(stack = 0, status = PlayerStatus.ELIMINATED, eliminatedAtHand = handNumber)
        } else p.copy(stack = stack)
    }
    val snapshot = history + copy(history = emptyList())
    val after = copy(players = updated, history = snapshot, lastResult = applied)
    if (after.winner != null) return Outcome.Ok(after)
    // Fewer than 2 active left (others absent): keep the roles, the screen blocks the next hand until someone returns.
    val newRoles = computeRoles(updated, afterPlayerId = roles.dealerId) ?: roles
    return Outcome.Ok(after.copy(handNumber = handNumber + 1, roles = newRoles).advanceClock(now))
}

/** Dealer = first active player after [afterPlayerId]'s seat (first active if null); null below 2 active players. */
internal fun computeRoles(players: List<Player>, afterPlayerId: Long?): Roles? {
    val active = players.filter { it.status == PlayerStatus.ACTIVE }
    if (active.size < 2) return null
    val start = players.indexOfFirst { it.id == afterPlayerId } + 1 // -1 (unknown or null) -> 0
    val dealer = (0 until players.size).map { players[(start + it) % players.size] }
        .first { it.status == PlayerStatus.ACTIVE }
    val dealerIdx = active.indexOf(dealer)
    val small = if (active.size == 2) dealer else active[(dealerIdx + 1) % active.size]
    val big = active[(active.indexOf(small) + 1) % active.size]
    return Roles(dealer.id, small.id, big.id)
}

/** Who acts first: [preFlop] = next active seat after the big blind, [postFlop] = first seat after the dealer. */
data class FirstToAct(val preFlop: Player, val postFlop: Player)

fun Game.firstToAct(): FirstToAct? {
    val afterDealer = if (roles.smallBlindId == roles.dealerId) roles.bigBlindId else roles.smallBlindId
    val bigBlindSeat = players.indexOfFirst { it.id == roles.bigBlindId }
    val preFlop = (1 until players.size).map { players[(bigBlindSeat + it) % players.size] }
        .firstOrNull { it.status == PlayerStatus.ACTIVE }
    val postFlop = players.firstOrNull { it.id == afterDealer }
    return if (preFlop == null || postFlop == null) null else FirstToAct(preFlop, postFlop)
}

/** Roster edits between hands. Players are never removed (computeRoles needs the previous dealer); use ABSENT. Roles, hand number and history are untouched. */
fun Game.addPlayer(name: String, afterPlayerId: Long, stack: Long = settings.startingStack): Outcome {
    val errors = listOfNotNull(GameError.UNKNOWN_PLAYER.takeIf { players.none { it.id == afterPlayerId } }) +
        // Eliminated names may be reused, but all 10 seats count.
        (validateNames(players.filter { it.status != PlayerStatus.ELIMINATED }.map { it.name } + name) +
            listOfNotNull(GameError.TOO_MANY_PLAYERS.takeIf { players.size >= 10 })).distinct().sortedBy { it.ordinal } +
        listOfNotNull(GameError.STACK_NOT_POSITIVE.takeIf { stack <= 0 })
    if (errors.isNotEmpty()) return Outcome.Rejected(errors)
    val at = players.indexOfFirst { it.id == afterPlayerId } + 1
    val added = players.toMutableList().apply { add(at, Player(nextPlayerId, name.trim(), stack)) }
    return Outcome.Ok(copy(players = added, nextPlayerId = nextPlayerId + 1))
}

/**
 * ACTIVE <-> ABSENT. ELIMINATED can be set or left here only when chips are not tracked (otherwise the stack decides,
 * see [setStack]), and never for the last player standing.
 */
fun Game.setPlayerStatus(playerId: Long, status: PlayerStatus): Outcome {
    val player = players.firstOrNull { it.id == playerId } ?: return Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER))
    if (settings.chipTrackingEnabled && PlayerStatus.ELIMINATED in listOf(player.status, status)) {
        return Outcome.Rejected(listOf(GameError.CANNOT_CHANGE_ELIMINATED))
    }
    if (status == PlayerStatus.ELIMINATED && winner != null) return Outcome.Rejected(listOf(GameError.GAME_OVER))
    // finishHand eliminates empty stacks: a player who comes back needs chips.
    val stack = if (status != PlayerStatus.ELIMINATED && player.stack == 0L) settings.startingStack else player.stack
    val outAt = if (status == PlayerStatus.ELIMINATED) handNumber else 0
    return Outcome.Ok(
        copy(players = players.map { if (it.id == playerId) it.copy(status = status, stack = stack, eliminatedAtHand = outAt) else it }),
    )
}

/**
 * Corrects a stack; an eliminated player comes back (rebuy). When that reopens a finished game, it moves on to the next
 * hand, which [finishHand] had not done.
 */
fun Game.setStack(playerId: Long, stack: Long): Outcome {
    if (players.none { it.id == playerId }) return Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER))
    if (stack <= 0) return Outcome.Rejected(listOf(GameError.STACK_NOT_POSITIVE))
    val updated = copy(
        players = players.map {
            if (it.id != playerId) it
            else it.copy(stack = stack, status = if (it.status == PlayerStatus.ELIMINATED) PlayerStatus.ACTIVE else it.status, eliminatedAtHand = 0)
        },
    )
    return Outcome.Ok(updated.reopenedFrom(this))
}

/** When [before] was a finished game and this one is not any more, moves on to the next hand. */
private fun Game.reopenedFrom(before: Game): Game =
    if (before.winner == null || winner != null) this
    else copy(handNumber = handNumber + 1, roles = computeRoles(players, roles.dealerId) ?: roles)

/** Half a starting stack: coming back must cost something, since no money is at stake. */
val Settings.rebuyStack: Long get() = maxOf(startingStack / 2, 1)

/**
 * Hands [player] still has to sit out before a rebuy (0 = now), or null when they have no rebuy: rebuys off, all used,
 * past [Settings.lastRebuyLevel], or not out. The wait is one round of the table, dropped when the game is over.
 */
fun Game.handsBeforeRebuy(player: Player): Int? = when {
    !settings.rebuysEnabled || player.status != PlayerStatus.ELIMINATED || player.rebuys >= settings.rebuysPerPlayer -> null
    settings.escalationEnabled && settings.levelIndexAt(handNumber) >= settings.lastRebuyLevel -> null
    winner != null -> 0
    else -> maxOf(player.eliminatedAtHand + activePlayers().size + 1 - handNumber, 0)
}

/** Brings an eliminated player back with [rebuyStack] chips, see [handsBeforeRebuy]. */
fun Game.rebuy(playerId: Long): Outcome {
    val player = players.firstOrNull { it.id == playerId } ?: return Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER))
    if (handsBeforeRebuy(player) != 0) return Outcome.Rejected(listOf(GameError.REBUY_NOT_ALLOWED))
    val back = player.copy(stack = settings.rebuyStack, status = PlayerStatus.ACTIVE, rebuys = player.rebuys + 1, eliminatedAtHand = 0)
    return Outcome.Ok(copy(players = players.map { if (it.id == playerId) back else it }).reopenedFrom(this))
}

/** [toIndex] is the player's final index in the new seat order, clamped to 0..size-1. */
fun Game.movePlayer(playerId: Long, toIndex: Int): Outcome {
    val player = players.firstOrNull { it.id == playerId } ?: return Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER))
    val rest = players - player
    val moved = rest.toMutableList().apply { add(toIndex.coerceIn(0, rest.size), player) }
    return Outcome.Ok(copy(players = moved))
}

/** Restores the game as it was before the last [finishHand]; roster and settings edits made since then are reverted too. */
fun Game.undo(): Outcome {
    val last = history.lastOrNull() ?: return Outcome.Rejected(listOf(GameError.NOTHING_TO_UNDO))
    return Outcome.Ok(last.copy(history = history.dropLast(1)))
}

/** Replaces the settings only, without moving the blinds being played (see [continuing]); rejects invalid settings, then a changed starting stack. History, roles and players are untouched. Switching to timed levels starts their clock at [now]. */
fun Game.withSettings(settings: Settings, now: Long = 0): Outcome {
    val errors = settings.validate() +
        listOfNotNull(GameError.STARTING_STACK_LOCKED.takeIf { settings.startingStack != this.settings.startingStack })
    if (errors.isNotEmpty()) return Outcome.Rejected(errors)
    val updated = copy(settings = settings.continuing(this.settings, handNumber))
    return Outcome.Ok(if (settings.timed && !this.settings.timed) updated.copy(levelStartedAt = now, pausedAt = 0) else updated)
}
