package com.pokerassistant.share

import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.firstToAct
import com.pokerassistant.domain.handsUntilNextLevel
import com.pokerassistant.domain.levelAt
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.nextLevelAt
import com.pokerassistant.domain.winner
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the host sends: [game] (without its history) for the Android app, [view] (already computed) for the web page, and
 * the [reports] received for the current hand.
 */
@Serializable
data class SharedGame(val game: Game?, val view: GameView?, val reports: List<HandReport> = emptyList())

@Serializable
data class GameView(
    val hand: Int, val level: Int, val blinds: BlindLevel, val nextBlinds: BlindLevel?, val handsLeft: Int?,
    val firstPreFlop: String?, val firstPostFlop: String?, val players: List<PlayerView>, val winner: String?,
)

/** [stack] is null when chips are not tracked. */
@Serializable
data class PlayerView(
    val id: Long, val name: String, val stack: Long?, val status: PlayerStatus, val dealer: Boolean, val smallBlind: Boolean, val bigBlind: Boolean,
)

internal val shareJson = Json {
    ignoreUnknownKeys = true // host and guest may run different versions
    encodeDefaults = true
}

fun sharedGameOf(game: Game?, reports: Collection<HandReport> = emptyList()): SharedGame {
    if (game == null) return SharedGame(null, null)
    val first = game.firstToAct()
    val view = GameView(
        hand = game.handNumber,
        level = game.settings.levelIndexAt(game.handNumber) + 1,
        blinds = game.settings.levelAt(game.handNumber),
        nextBlinds = game.settings.nextLevelAt(game.handNumber),
        handsLeft = game.settings.handsUntilNextLevel(game.handNumber),
        firstPreFlop = first?.preFlop?.name,
        firstPostFlop = first?.postFlop?.name,
        players = game.players.map {
            PlayerView(
                it.id, it.name, it.stack.takeIf { game.settings.chipTrackingEnabled }, it.status,
                it.id == game.roles.dealerId, it.id == game.roles.smallBlindId, it.id == game.roles.bigBlindId,
            )
        },
        winner = game.winner?.name,
    )
    return SharedGame(game.copy(history = emptyList()), view, reports.filter { it.hand == game.handNumber })
}
