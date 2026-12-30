package com.pokerassistant.ui

import androidx.lifecycle.ViewModel
import com.pokerassistant.data.GameStore
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.Outcome
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.addPlayer
import com.pokerassistant.domain.finishHand
import com.pokerassistant.domain.movePlayer
import com.pokerassistant.domain.newGame
import com.pokerassistant.domain.rebuy
import com.pokerassistant.domain.scaledToChips
import com.pokerassistant.domain.setPlayerStatus
import com.pokerassistant.domain.setStack
import com.pokerassistant.domain.togglePause
import com.pokerassistant.domain.undo
import com.pokerassistant.domain.withSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException

/** Holds the current game. Every action returns the domain errors (empty = success); on success the new state is saved at once. */
class GameViewModel(private val store: GameStore, private val now: () -> Long = System::currentTimeMillis) : ViewModel() {
    private val _game = MutableStateFlow(store.load())
    val game: StateFlow<Game?> = _game

    /** Replaces any existing game. */
    fun startNewGame(names: List<String>, settings: Settings): List<GameError> = apply(newGame(names, settings.scaledToChips(names.size), now()))

    fun finishHand(result: HandResult?): List<GameError> = update { it.finishHand(result, now()) }

    fun addPlayer(name: String, afterPlayerId: Long, stack: Long): List<GameError> =
        update { it.addPlayer(name, afterPlayerId, stack) }

    fun setPlayerStatus(playerId: Long, status: PlayerStatus): List<GameError> =
        update { it.setPlayerStatus(playerId, status) }

    fun setStack(playerId: Long, stack: Long): List<GameError> = update { it.setStack(playerId, stack) }

    fun rebuy(playerId: Long): List<GameError> = update { it.rebuy(playerId) }

    fun togglePause(): List<GameError> = update { Outcome.Ok(it.togglePause(now())) }

    fun movePlayer(playerId: Long, toIndex: Int): List<GameError> = update { it.movePlayer(playerId, toIndex) }

    fun updateSettings(settings: Settings): List<GameError> = update { it.withSettings(settings, now()) }

    fun undo(): List<GameError> = update { it.undo() }

    fun abandonGame() {
        _game.value = null
        store.clear()
    }

    private fun update(action: (Game) -> Outcome): List<GameError> {
        val current = _game.value ?: return emptyList() // shortcut: no game = silent no-op, UI never offers actions then
        return apply(action(current))
    }

    private fun apply(outcome: Outcome): List<GameError> = when (outcome) {
        is Outcome.Ok -> {
            _game.value = outcome.game
            try {
                store.save(outcome.game)
            } catch (_: IOException) {
                // shortcut: a failed save is silent, the game goes on in memory and the next successful action saves again
            }
            emptyList()
        }
        is Outcome.Rejected -> outcome.errors
    }
}
