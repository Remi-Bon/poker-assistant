package com.pokerassistant.domain

import kotlinx.serialization.Serializable

@Serializable
data class HandResult(val gains: Map<Long, Long>, val payments: Map<Long, Long>)

fun newGame(names: List<String>, settings: Settings): Outcome {
    val errors = validateNames(names) + settings.validate()
    if (errors.isNotEmpty()) return Outcome.Rejected(errors)
    val players = names.mapIndexed { i, name -> Player(i + 1L, name.trim(), settings.startingStack) }
    val roles = computeRoles(players, afterPlayerId = null)!!
    return Outcome.Ok(Game(players, settings, handNumber = 1, roles = roles, nextPlayerId = players.size + 1L))
}

fun Game.activePlayers(): List<Player> = players.filter { it.status == PlayerStatus.ACTIVE }

val Game.winner: Player?
    get() = players.filter { it.status != PlayerStatus.ELIMINATED }.singleOrNull()

/** Moves to the next hand. [result] is not applied yet. */
fun Game.finishHand(result: HandResult? = null): Outcome {
    if (winner != null) return Outcome.Rejected(listOf(GameError.GAME_OVER))
    val newRoles = computeRoles(players, afterPlayerId = roles.dealerId)
        ?: return Outcome.Rejected(listOf(GameError.NOT_ENOUGH_ACTIVE_PLAYERS))
    return Outcome.Ok(copy(handNumber = handNumber + 1, roles = newRoles, history = history + copy(history = emptyList())))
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

/** Roster edits between hands. Players are never removed (computeRoles needs the previous dealer); use ABSENT. Roles, hand number and history are untouched. */
fun Game.addPlayer(name: String, afterPlayerId: Long, stack: Long = settings.startingStack): Outcome {
    val errors = listOfNotNull(GameError.UNKNOWN_PLAYER.takeIf { players.none { it.id == afterPlayerId } }) +
        validateNames(players.map { it.name } + name) +
        listOfNotNull(GameError.STACK_NOT_POSITIVE.takeIf { stack <= 0 })
    if (errors.isNotEmpty()) return Outcome.Rejected(errors)
    val at = players.indexOfFirst { it.id == afterPlayerId } + 1
    val added = players.toMutableList().apply { add(at, Player(nextPlayerId, name.trim(), stack)) }
    return Outcome.Ok(copy(players = added, nextPlayerId = nextPlayerId + 1))
}

/** ACTIVE <-> ABSENT only; an ELIMINATED player cannot change, nor be set to ELIMINATED here. */
fun Game.setPlayerStatus(playerId: Long, status: PlayerStatus): Outcome {
    val player = players.firstOrNull { it.id == playerId } ?: return Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER))
    if (player.status == PlayerStatus.ELIMINATED || status == PlayerStatus.ELIMINATED) {
        return Outcome.Rejected(listOf(GameError.CANNOT_CHANGE_ELIMINATED))
    }
    return Outcome.Ok(copy(players = players.map { if (it.id == playerId) it.copy(status = status) else it }))
}

/** [toIndex] is the player's final index in the new seat order, clamped to 0..size-1. */
fun Game.movePlayer(playerId: Long, toIndex: Int): Outcome {
    val player = players.firstOrNull { it.id == playerId } ?: return Outcome.Rejected(listOf(GameError.UNKNOWN_PLAYER))
    val rest = players - player
    val moved = rest.toMutableList().apply { add(toIndex.coerceIn(0, rest.size), player) }
    return Outcome.Ok(copy(players = moved))
}
