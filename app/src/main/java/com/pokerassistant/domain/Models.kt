package com.pokerassistant.domain

import kotlinx.serialization.Serializable

@Serializable
enum class PlayerStatus { ACTIVE, ABSENT, ELIMINATED }

@Serializable
data class Player(
    val id: Long, val name: String, val stack: Long, val status: PlayerStatus = PlayerStatus.ACTIVE,
    val rebuys: Int = 0,
    /** Hand on which an eliminated player went out; 0 = still in. */
    val eliminatedAtHand: Int = 0,
)

@Serializable
data class BlindLevel(val smallBlind: Long, val bigBlind: Long)

@Serializable
data class Settings(
    val startingStack: Long = 1000,
    val chipTrackingEnabled: Boolean = true,
    val escalationEnabled: Boolean = true,
    val handsPerLevel: Int = 8,
    val levels: List<BlindLevel> = BlindLevels.generate(20, 12),
    /** Big-blind multiplier per level, used by [levels] and to extend them past their end; see [scaledToChips]. */
    val growth: Double = 1.5,
    /** Chips added to the big blind at every level; 0 = automatic ([growth] based, see [scaledToChips]). */
    val fixedIncrement: Long = 0,
    /** Hand on which level [baseLevel] started; both move when the settings change mid-game, see [continuing]. */
    val baseHand: Int = 1,
    val baseLevel: Int = 0,
    /** Big blind of [baseLevel] after a change of blind mode mid-game; 0 = read it from [levels]. */
    val baseBigBlind: Long = 0,
    /** Length of a level on the clock; 0 = levels are counted in hands ([handsPerLevel]). */
    val minutesPerLevel: Int = 0,
    /** Levels gained on the clock since [baseLevel]. */
    val timedLevels: Int = 0,
    val rebuysEnabled: Boolean = false,
    val rebuysPerPlayer: Int = 1,
    /** No rebuy after this level (1 = the first one); ignored when the blinds do not rise. */
    val lastRebuyLevel: Int = 6,
)

@Serializable
data class Roles(val dealerId: Long, val smallBlindId: Long, val bigBlindId: Long)

/** [players] is the seat order, clockwise. Snapshots in [history] have an empty history themselves. */
@Serializable
data class Game(
    val players: List<Player>,
    val settings: Settings,
    val handNumber: Int,
    val roles: Roles,
    val nextPlayerId: Long,
    val history: List<Game> = emptyList(),
    /** Result of the hand that led to this state; null = first hand, or a hand ended without a result. */
    val lastResult: HandResult? = null,
    /** Clock of the timed levels, in epoch milliseconds; [pausedAt] is 0 while it runs. */
    val levelStartedAt: Long = 0,
    val pausedAt: Long = 0,
)

enum class GameError {
    TOO_FEW_PLAYERS, TOO_MANY_PLAYERS, NAME_BLANK, NAME_DUPLICATE, NAME_TOO_LONG, UNKNOWN_PLAYER,
    CANNOT_CHANGE_ELIMINATED, GAIN_NOT_POSITIVE, PAYMENT_NOT_POSITIVE, PAYMENT_EXCEEDS_STACK, UNBALANCED,
    WINNER_ALSO_PAYS, NOT_ENOUGH_ACTIVE_PLAYERS, GAME_OVER, NOTHING_TO_UNDO, STARTING_STACK_LOCKED,
    STACK_NOT_POSITIVE, HANDS_PER_LEVEL_NOT_POSITIVE, LEVELS_EMPTY, REBUY_NOT_ALLOWED,
}
