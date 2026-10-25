package com.pokerassistant.ui

import androidx.annotation.StringRes
import com.pokerassistant.R
import com.pokerassistant.domain.GameError

/** French message for [this]; errors a screen does not expect fall back to a generic one. */
@StringRes
fun GameError.toMessageRes(): Int = when (this) {
    GameError.GAIN_NOT_POSITIVE -> R.string.error_gain_not_positive
    GameError.PAYMENT_NOT_POSITIVE -> R.string.error_payment_not_positive
    GameError.PAYMENT_EXCEEDS_STACK -> R.string.error_payment_exceeds_stack
    GameError.UNBALANCED -> R.string.error_unbalanced
    GameError.WINNER_ALSO_PAYS -> R.string.error_winner_also_pays
    GameError.UNKNOWN_PLAYER -> R.string.error_unknown_player
    GameError.NOT_ENOUGH_ACTIVE_PLAYERS -> R.string.error_not_enough_active_players
    GameError.GAME_OVER -> R.string.error_game_over
    else -> R.string.error_generic
}
