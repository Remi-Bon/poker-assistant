package com.pokerassistant.ui

import androidx.annotation.StringRes
import com.pokerassistant.R
import com.pokerassistant.domain.GameError

/** French message for [this]; exhaustive, so a new [GameError] fails to compile until it gets a message. */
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
    GameError.TOO_FEW_PLAYERS -> R.string.error_too_few_players
    GameError.TOO_MANY_PLAYERS -> R.string.error_too_many_players
    GameError.NAME_BLANK -> R.string.error_name_blank
    GameError.NAME_DUPLICATE -> R.string.error_name_duplicate
    GameError.NAME_TOO_LONG -> R.string.error_name_too_long
    GameError.CANNOT_CHANGE_ELIMINATED -> R.string.error_cannot_change_eliminated
    GameError.NOTHING_TO_UNDO -> R.string.error_nothing_to_undo
    GameError.STARTING_STACK_LOCKED -> R.string.error_starting_stack_locked
    GameError.STACK_NOT_POSITIVE -> R.string.error_stack_not_positive
    GameError.HANDS_PER_LEVEL_NOT_POSITIVE -> R.string.error_hands_per_level_not_positive
    GameError.LEVELS_EMPTY -> R.string.error_levels_empty
    GameError.REBUY_NOT_ALLOWED -> R.string.error_rebuy_not_allowed
}
