package com.pokerassistant.share

import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameSummary
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.firstToAct
import com.pokerassistant.domain.handsUntilNextLevel
import com.pokerassistant.domain.levelAt
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.msUntilNextLevel
import com.pokerassistant.domain.nextLevelAt
import com.pokerassistant.domain.summary
import com.pokerassistant.domain.timed
import com.pokerassistant.domain.winner
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the host sends: [game] (without its history) for the Android app, [view] (already computed) for the web page, and
 * the [reports] received for the current hand. [now] is the host's time: the two phones' clocks may differ.
 */
@Serializable
data class SharedGame(val game: Game?, val view: GameView?, val reports: List<HandReport> = emptyList(), val now: Long = 0) {
    /** [game] with its level clock moved to this phone's time, [localNow]. */
    fun gameAt(localNow: Long): Game? = game?.takeIf { it.settings.timed }?.let {
        val shift = localNow - now
        it.copy(levelStartedAt = it.levelStartedAt + shift, pausedAt = if (it.pausedAt > 0) it.pausedAt + shift else 0)
    } ?: game
}

/** [msLeft] is null when levels are not timed; [handsLeft] when they are. [summary] is null until the game is over. */
@Serializable
data class GameView(
    val hand: Int, val level: Int, val blinds: BlindLevel, val nextBlinds: BlindLevel?, val handsLeft: Int?,
    val firstPreFlop: String?, val firstPostFlop: String?, val players: List<PlayerView>, val winner: String?,
    val msLeft: Long? = null, val paused: Boolean = false, val summary: GameSummary? = null,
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

fun sharedGameOf(game: Game?, reports: Collection<HandReport> = emptyList(), now: Long = System.currentTimeMillis()): SharedGame {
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
        msLeft = game.msUntilNextLevel(now),
        paused = game.pausedAt > 0,
        summary = game.summary(),
    )
    return SharedGame(game.copy(history = emptyList()), view, reports.filter { it.hand == game.handNumber }, now)
}
