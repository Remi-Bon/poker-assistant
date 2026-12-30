package com.pokerassistant.domain

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

object BlindLevels {
    /** Keeps very long games far from Long overflow. */
    private const val MAX_RAW = 1e12

    /**
     * Big blind of rank i = start * growth^i, rounded (half up) to a step payable in chips: 10 below 100, else
     * 5 * 10^(digits - 2). Level 0 is exactly [startBigBlind]; never below 10; strictly increasing.
     */
    fun generate(startBigBlind: Long, count: Int, growth: Double = 1.5): List<BlindLevel> {
        var previous = 0L
        return List(count) { i ->
            val raw = minOf(startBigBlind * growth.pow(i), MAX_RAW)
            val step = if (raw < 100) 10L else 5 * 10.0.pow(floor(log10(raw)).toInt() - 1).toLong()
            var big = if (i == 0) startBigBlind else maxOf(floor(raw / step + 0.5).toLong() * step, 10L)
            if (big <= previous) big = previous + step
            previous = big
            BlindLevel(smallBlind = (big + 1) / 2, bigBlind = big)
        }
    }
}

/** Zero-based level rank played at [handNumber]; may exceed [Settings.levels]' last index (see [levelAt]). */
fun Settings.levelIndexAt(handNumber: Int): Int =
    baseLevel + when {
        !escalationEnabled -> 0
        timed -> timedLevels
        else -> (handNumber - baseHand) / handsPerLevel
    }

/** True when the blinds rise with the clock instead of the hands. */
val Settings.timed: Boolean get() = escalationEnabled && minutesPerLevel > 0

/** Time left on the clock of the current level; null when levels are not timed. At 0 the blinds rise on the next hand. */
fun Game.msUntilNextLevel(now: Long): Long? {
    if (!settings.timed) return null
    val elapsed = (if (pausedAt > 0) pausedAt else now) - levelStartedAt
    return (settings.minutesPerLevel * 60_000L - elapsed.coerceAtLeast(0)).coerceAtLeast(0)
}

/** Stops the clock of the timed levels, or starts it again where it stopped. */
fun Game.togglePause(now: Long): Game =
    if (pausedAt > 0) copy(levelStartedAt = levelStartedAt + now - pausedAt, pausedAt = 0) else copy(pausedAt = now)

/**
 * Called when a new hand starts: resumes a paused clock, then moves up one level if its time is over. Never more than
 * one level per hand, so a phone left alone for hours does not make the blinds explode.
 */
internal fun Game.advanceClock(now: Long): Game {
    val running = if (pausedAt > 0) togglePause(now) else this
    if (running.msUntilNextLevel(now) != 0L) return running
    return running.copy(settings = settings.copy(timedLevels = settings.timedLevels + 1), levelStartedAt = now)
}

/**
 * Past the end of [Settings.levels] the blinds keep growing by the same 1.5x per level, so a game cannot stall on a
 * plateau. Requires [validate] to pass first (non-empty levels, positive handsPerLevel).
 */
fun Settings.levelAt(handNumber: Int): BlindLevel = blindsOfLevel(levelIndexAt(handNumber))

private fun Settings.blindsOfLevel(i: Int): BlindLevel {
    if (baseBigBlind > 0) {
        val steps = i - baseLevel
        if (fixedIncrement == 0L) return BlindLevels.generate(baseBigBlind, steps + 1, growth).last()
        val big = baseBigBlind + steps * fixedIncrement
        return BlindLevel(smallBlind = (big + 1) / 2, bigBlind = big)
    }
    if (fixedIncrement > 0) {
        val big = levels.first().bigBlind + i * fixedIncrement
        return BlindLevel(smallBlind = (big + 1) / 2, bigBlind = big)
    }
    return levels.getOrNull(i) ?: BlindLevels.generate(levels.last().bigBlind, i - levels.lastIndex + 1, growth).last()
}

/** The big blind of the last level targets this fraction of all chips in play (a heads-up endgame of ~10 big blinds). */
private const val FINAL_BLIND_SHARE = 10.0

/**
 * Regenerates [Settings.levels] (same count and first big blind) so the last one reaches 1/[FINAL_BLIND_SHARE] of the
 * chips in play, i.e. a game lasts about levels.size * handsPerLevel hands whatever the stack or player count.
 * Growth is kept in 1.2..2.0 per level. No-op without levels.
 */
fun Settings.scaledToChips(playerCount: Int): Settings {
    if (levels.isEmpty() || fixedIncrement > 0) return this
    val start = levels.first().bigBlind
    val ratio = playerCount * startingStack / FINAL_BLIND_SHARE / start
    val g = ratio.pow(1.0 / maxOf(levels.size - 1, 1)).coerceIn(1.2, 2.0)
    return copy(growth = g, levels = BlindLevels.generate(start, levels.size, g))
}

/** Null only when escalation is off. */
fun Settings.nextLevelAt(handNumber: Int): BlindLevel? =
    if (escalationEnabled) blindsOfLevel(levelIndexAt(handNumber) + 1) else null

/** Null when escalation is off or timed. Requires [validate] to pass first. */
fun Settings.handsUntilNextLevel(handNumber: Int): Int? =
    if (escalationEnabled && !timed) handsPerLevel - (handNumber - baseHand) % handsPerLevel else null

/**
 * These settings, replacing [old] during hand [handNumber]: the level and its blinds stay the ones being played, only
 * what follows changes. A new first big blind is applied at once (as is when the blinds do not rise).
 */
internal fun Settings.continuing(old: Settings, handNumber: Int): Settings {
    val sameStart = levels.first() == old.levels.first()
    if (sameStart && escalationEnabled == old.escalationEnabled && handsPerLevel == old.handsPerLevel &&
        fixedIncrement == old.fixedIncrement && timed == old.timed
    ) return copy(baseHand = old.baseHand, baseLevel = old.baseLevel, baseBigBlind = old.baseBigBlind, timedLevels = old.timedLevels)
    val levelStart = if (old.escalationEnabled && !old.timed) handNumber - (handNumber - old.baseHand) % old.handsPerLevel else handNumber
    val levelsStillApply = old.baseBigBlind == 0L && fixedIncrement == old.fixedIncrement
    return copy(
        baseHand = maxOf(levelStart, handNumber - handsPerLevel + 1), // a shorter level ends after this hand at the earliest
        timedLevels = 0,
        baseLevel = if (sameStart || escalationEnabled) old.levelIndexAt(handNumber) else 0,
        baseBigBlind = if (!sameStart || levelsStillApply) 0 else old.levelAt(handNumber).bigBlind,
    )
}
